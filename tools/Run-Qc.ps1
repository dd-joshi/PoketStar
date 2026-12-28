param(
    [Parameter(Mandatory = $true)][string]$Serial,
    [string]$Adb = 'C:\Android\platform-tools\adb.exe',
    [string]$ScreenshotSet = 'qc-after'
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if ($ScreenshotSet -notmatch '^[a-zA-Z0-9_-]+$') { throw 'Use a simple screenshot folder name.' }
$isEmulator = & $Adb -s $Serial shell getprop ro.kernel.qemu
if ($LASTEXITCODE -ne 0 -or "$isEmulator".Trim() -ne '1') {
    throw 'QC uses fixture data. Select a running Android emulator, never a household phone.'
}

Push-Location $projectRoot
try {
    & .\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Gradle QC failed.' }
    foreach ($apk in @('app/build/outputs/apk/debug/app-debug.apk', 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk')) {
        & $Adb -s $Serial install -r $apk
        if ($LASTEXITCODE -ne 0) { throw "Failed to install $apk" }
    }
    $outputDirectory = Join-Path $projectRoot 'docs/qc/after'
    New-Item -ItemType Directory -Force -Path $outputDirectory | Out-Null
    $result = & $Adb -s $Serial shell am instrument -w -r -e screenshots $ScreenshotSet -e class com.lab.gharboard.FlowQcTest,com.lab.gharboard.RepositoryQcTest,com.lab.gharboard.WifiPatchQcTest,com.lab.gharboard.MainActivityQcTest,com.lab.gharboard.LanguageQcTest,com.lab.gharboard.SharedPhoneQcTest com.lab.gharboard.test/androidx.test.runner.AndroidJUnitRunner
    $result | Set-Content -Encoding UTF8 -LiteralPath (Join-Path $outputDirectory 'instrumentation.log')
    $result | Write-Output
    if (($result -join "`n") -notmatch 'OK \(13 tests\)') { throw 'Device QC failed; see instrumentation.log.' }
    & $Adb -s $Serial pull "/sdcard/Android/data/com.lab.gharboard/files/$ScreenshotSet" $outputDirectory
    if ($LASTEXITCODE -ne 0) { throw 'Could not retrieve screenshots.' }
} finally {
    Pop-Location
}
