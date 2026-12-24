$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$src = $PSScriptRoot
$out = Join-Path $root 'build'
$bt = 'C:\Android\sdk\build-tools\36.0.0'
$aj = 'C:\Android\sdk\platforms\android-36\android.jar'

Remove-Item -Recurse -Force "$out\gen","$out\classes","$out\dex" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "$out\gen","$out\classes","$out\dex" -Force | Out-Null

& "$bt\aapt2.exe" compile --dir "$src\res" -o "$out\compiled_res.zip"
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile failed' }
& "$bt\aapt2.exe" link -o "$out\base.apk" -I $aj --manifest "$src\AndroidManifest.xml" "$out\compiled_res.zip" --java "$out\gen" --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link failed' }

$files = @()
$files += (Get-ChildItem -Recurse "$out\gen" -Filter *.java | ForEach-Object FullName)
$files += (Get-ChildItem -Recurse "$src\java" -Filter *.java | ForEach-Object FullName)
& javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -classpath $aj -d "$out\classes" $files
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

& "$bt\d8.bat" --release --lib $aj --min-api 29 --output "$out\dex" (Get-ChildItem -Recurse "$out\classes" -Filter *.class | ForEach-Object FullName)
if ($LASTEXITCODE -ne 0) { throw 'd8 failed' }

Copy-Item "$out\base.apk" "$out\unsigned.apk" -Force
python -c "import zipfile; z=zipfile.ZipFile(r'$out\unsigned.apk','a',zipfile.ZIP_DEFLATED); z.write(r'$out\dex\classes.dex','classes.dex'); z.close()"
if ($LASTEXITCODE -ne 0) { throw 'zip failed' }

& "$bt\zipalign.exe" -f 4 "$out\unsigned.apk" "$out\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'zipalign failed' }

if (-not (Test-Path "$out\qb.keystore")) {
    & keytool -genkeypair -keystore "$out\qb.keystore" -storepass android -keypass android -alias qb -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Quanye, OU=Tools, O=Local, L=Changsha, C=CN"
}

$apk = Join-Path $root 'quickbar-1.5.0.apk'
& "$bt\apksigner.bat" sign --ks "$out\qb.keystore" --ks-pass pass:android --key-pass pass:android --out $apk "$out\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'apksigner failed' }

& "$bt\apksigner.bat" verify --verbose $apk
Get-Item $apk | Select-Object FullName, Length, LastWriteTime
