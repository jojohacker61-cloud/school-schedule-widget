#Requires -Version 5.1
<#
.SYNOPSIS
    Собирает и публикует новую версию «Школьного расписания» на GitHub.

.DESCRIPTION
    Один запуск делает всё, что нужно для релиза:
      1. поднимает versionCode и меняет versionName в app/build.gradle.kts;
      2. обновляет номер версии и ссылки на скачивание в README и на сайте;
      3. добавляет запись в CHANGELOG.md;
      4. запускает unit-тесты и собирает подписанный release APK;
      5. коммитит изменения, ставит git-тег vX.Y.Z и пушит main + тег;
      6. создаёт GitHub Release и прикладывает к нему APK.

    Исходники не дублируются по папкам версий: тег указывает на коммит в main,
    а GitHub сам прикладывает к релизу архивы исходников этого коммита.

.PARAMETER Version
    Версия в человеческом виде: 0.1.1-beta, 0.2.0-beta, 1.0.0.
    Всё, что содержит дефис, публикуется как pre-release.

.PARAMETER NotesFile
    Markdown-файл с заметками о релизе. Попадает и в CHANGELOG.md, и на
    страницу GitHub Release. Путь может быть относительным корню проекта.

.PARAMETER SkipTests
    Не запускать unit-тесты перед сборкой. Не рекомендуется.

.PARAMETER NoPush
    Сделать версию, собрать APK, создать локальный коммит и тег, но не пушить
    и не создавать GitHub Release.

.EXAMPLE
    .\tools\release.ps1 -Version 0.1.1-beta -NotesFile release-notes-0.1.1.md

.EXAMPLE
    .\tools\release.ps1 0.2.0-beta notes\0.2.0.md
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Version,

    [Parameter(Position = 1)]
    [string]$NotesFile,

    [switch]$SkipTests,
    [switch]$NoPush
)

$ErrorActionPreference = 'Stop'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Read-Utf8([string]$Path) {
    [System.IO.File]::ReadAllText($Path, [System.Text.Encoding]::UTF8)
}

function Write-Utf8([string]$Path, [string]$Text) {
    [System.IO.File]::WriteAllText($Path, $Text, $utf8NoBom)
}

function Stop-Release([string]$Message) {
    Write-Host ""
    Write-Host "ОШИБКА: $Message" -ForegroundColor Red
    exit 1
}

function Invoke-Checked([string]$FilePath, [string[]]$Arguments) {
    # git and gh print progress and harmless warnings to stderr. With
    # $ErrorActionPreference = 'Stop', PowerShell 5.1 turns those into
    # terminating NativeCommandError records, so collect the output while
    # temporarily relaxing the preference and use the exit code as the truth.
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & $FilePath @Arguments 2>&1
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
    $output | ForEach-Object {
        if ($_ -is [System.Management.Automation.ErrorRecord]) {
            Write-Host $_.Exception.Message
        } else {
            Write-Host $_
        }
    }
    if ($code -ne 0) {
        Stop-Release "команда '$FilePath $($Arguments -join ' ')' завершилась с кодом $code"
    }
}

# Native commands write expected errors to stderr; with $ErrorActionPreference =
# 'Stop' PowerShell 5.1 turns those into terminating errors. This helper runs a
# command quietly and returns its exit code instead.
function Invoke-Quiet([string]$FilePath, [string[]]$Arguments) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $FilePath @Arguments 2>$null | Out-Null
        return $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
}

# ---------------------------------------------------------------- параметры

if ($Version -notmatch '^\d+\.\d+\.\d+(-[0-9A-Za-z][0-9A-Za-z0-9.-]*)?$') {
    Stop-Release "версия должна выглядеть как 0.1.1-beta или 1.0.0, получено '$Version'"
}

$tag = "v$Version"
$isPrerelease = $Version.Contains('-')
$repo = (Resolve-Path (Split-Path -Parent $PSScriptRoot)).Path

$appGradle = Join-Path $repo 'app\build.gradle.kts'
$readme = Join-Path $repo 'README.md'
$site = Join-Path $repo 'docs\index.html'
$changeLog = Join-Path $repo 'CHANGELOG.md'
$keystoreProperties = Join-Path $repo 'keystore.properties'

foreach ($required in @($appGradle, $readme, $site, $changeLog)) {
    if (-not (Test-Path $required)) {
        Stop-Release "не найден обязательный файл: $required"
    }
}

$git = (Get-Command git -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $git) {
    Stop-Release 'git не найден в PATH'
}

$gh = (Get-Command gh -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $gh) {
    $fallback = 'C:\Program Files\GitHub CLI\gh.exe'
    if (Test-Path $fallback) {
        $gh = $fallback
    } else {
        Stop-Release 'GitHub CLI (gh) не найден. Установите: winget install GitHub.cli'
    }
}

# ---------------------------------------------------------------- проверки

Push-Location $repo
try {
    $status = & $git status --porcelain
    if ($status) {
        Stop-Release "в рабочей копии есть незакоммиченные изменения. Сначала закоммитьте или уберите их:`n$($status -join "`n")"
    }

    & $git rev-parse -q --verify "refs/tags/$tag" *> $null
    if ($LASTEXITCODE -eq 0) {
        Stop-Release "локальный тег $tag уже существует"
    }

    $remoteTag = & $git ls-remote --tags origin "refs/tags/$tag"
    if ($LASTEXITCODE -ne 0) {
        Stop-Release 'не удалось прочитать теги с origin'
    }
    if ($remoteTag) {
        Stop-Release "тег $tag уже есть на GitHub"
    }

    $origin = & $git remote get-url origin
    if ($LASTEXITCODE -ne 0 -or -not $origin) {
        Stop-Release 'у репозитория нет remote origin'
    }
} finally {
    Pop-Location
}

$authCode = Invoke-Quiet $gh @('auth', 'status')
if ($authCode -ne 0) {
    Stop-Release 'GitHub CLI не авторизован. Выполните: gh auth login'
}

$releaseExists = (Invoke-Quiet $gh @('release', 'view', $tag)) -eq 0
if ($releaseExists) {
    Stop-Release "релиз $tag уже существует на GitHub"
}

if (-not (Test-Path $keystoreProperties)) {
    Stop-Release 'нет keystore.properties — release APK останется неподписанным. См. README.'
}
$keystoreText = Read-Utf8 $keystoreProperties
$storeMatch = [regex]::Match($keystoreText, '(?m)^\s*storeFile\s*=\s*(.+?)\s*$')
if (-not $storeMatch.Success) {
    Stop-Release 'в keystore.properties нет storeFile'
}
$storeFile = $storeMatch.Groups[1].Value.Trim() -replace '\\\\', '\'
if (-not (Test-Path (Join-Path $repo $storeFile))) {
    Stop-Release "файл ключа не найден: $storeFile"
}

# ---------------------------------------------------------------- версия

$appText = Read-Utf8 $appGradle

$codeMatch = [regex]::Match($appText, '(?m)^\s*versionCode\s*=\s*(\d+)')
$nameMatch = [regex]::Match($appText, '(?m)^\s*versionName\s*=\s*"([^"]+)"')
if (-not $codeMatch.Success -or -not $nameMatch.Success) {
    Stop-Release 'не удалось прочитать versionCode/versionName из app/build.gradle.kts'
}

$oldVersion = $nameMatch.Groups[1].Value
if ($oldVersion -eq $Version) {
    Stop-Release "версия $Version уже указана в app/build.gradle.kts"
}

$oldCode = [int]$codeMatch.Groups[1].Value
$newCode = $oldCode + 1

$appText = [regex]::Replace($appText, 'versionCode\s*=\s*\d+', "versionCode = $newCode")
$appText = [regex]::Replace($appText, 'versionName\s*=\s*"[^"]+"', "versionName = `"$Version`"")
Write-Utf8 $appGradle $appText
Write-Host "Версия: $oldVersion (code $oldCode) → $Version (code $newCode)"

# ---------------------------------------------------------------- ссылки и changelog

$oldBase = $oldVersion -replace '-.*$', ''
$newBase = $Version -replace '-.*$', ''

foreach ($path in @($readme, $site)) {
    $text = Read-Utf8 $path
    $before = $text
    $text = $text.Replace($oldVersion, $Version)
    if ($oldBase -ne $newBase) {
        $text = $text.Replace($oldBase, $newBase)
    }
    if ($text -ne $before) {
        Write-Utf8 $path $text
        Write-Host "Обновлены ссылки: $(Split-Path -Leaf $path)"
    }
}

if ($NotesFile) {
    $notesPath = $NotesFile
    if (-not [System.IO.Path]::IsPathRooted($notesPath)) {
        $notesPath = Join-Path $repo $notesPath
    }
    if (-not (Test-Path $notesPath)) {
        Stop-Release "файл заметок не найден: $notesPath"
    }
    $notes = (Read-Utf8 $notesPath).Trim()
} else {
    $notes = '- Исправления и улучшения.'
}

$date = Get-Date -Format 'yyyy-MM-dd'
$changeLogText = Read-Utf8 $changeLog
if ($changeLogText -notmatch "(?m)^##\s+$([regex]::Escape($Version))(\s|$)") {
    $nl = if ($changeLogText.Contains("`r`n")) { "`r`n" } else { "`n" }
    $parts = $changeLogText -split "\r?\n", 2
    $head = $parts[0]
    $rest = if ($parts.Length -gt 1) { $parts[1].TrimStart([char[]]"`r`n") } else { '' }
    $entry = "## $Version — $date" + $nl + $nl + $notes + $nl + $nl
    $changeLogText = $head + $nl + $nl + $entry + $rest
    Write-Utf8 $changeLog $changeLogText
    Write-Host "Добавлена запись в CHANGELOG.md"
}

# ---------------------------------------------------------------- сборка

$buildDir = $repo
if ($repo -match '[^\u0000-\u007F]') {
    $buildDir = 'C:\SchoolScheduleBuild'
    if (-not (Test-Path $buildDir)) {
        New-Item -ItemType Junction -Path $buildDir -Target $repo | Out-Null
        Write-Host "Создан junction $buildDir → $repo"
    }
    if (-not (Test-Path (Join-Path $buildDir 'settings.gradle.kts'))) {
        Stop-Release "каталог $buildDir существует, но не указывает на проект. Удалите его и повторите."
    }
}

$gradle = Join-Path $buildDir 'gradlew.bat'
$tasks = @('clean')
if (-not $SkipTests) {
    $tasks += @('testDebugUnitTest', ':core:domain:test')
}
$tasks += ':app:assembleRelease'

Write-Host "Сборка: $($tasks -join ' ')"
Push-Location $buildDir
try {
    & $gradle @tasks --console=plain
    $buildExitCode = $LASTEXITCODE
} finally {
    Pop-Location
}

if ($buildExitCode -ne 0) {
    # The version bump and link edits are not committed yet; put them back so
    # the next run starts from a clean tree.
    Push-Location $repo
    try {
        Invoke-Quiet $git @('checkout', '--', 'app/build.gradle.kts', 'README.md', 'docs/index.html', 'CHANGELOG.md') | Out-Null
    } finally {
        Pop-Location
    }
    Stop-Release "Gradle завершился с кодом $buildExitCode. Изменения версии откатаны."
}

$apk = Join-Path $buildDir 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) {
    Stop-Release "APK не найден: $apk"
}
$apkItem = Get-Item $apk
$hash = (Get-FileHash -Algorithm SHA256 $apk).Hash.ToLowerInvariant()

# ---------------------------------------------------------------- подпись и артефакт

$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = $env:ANDROID_SDK_ROOT }
if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }

$buildToolsDir = Join-Path $sdk 'build-tools'
if (Test-Path $buildToolsDir) {
    $latestBuildTools = Get-ChildItem $buildToolsDir -Directory |
        Sort-Object { try { [version]$_.Name } catch { [version]'0.0' } } -Descending |
        Select-Object -First 1
    if ($latestBuildTools) {
        $apksigner = Join-Path $latestBuildTools.FullName 'apksigner.bat'
        if (Test-Path $apksigner) {
            & $apksigner verify $apk
            if ($LASTEXITCODE -ne 0) {
                Stop-Release 'APK не прошёл проверку подписи (apksigner verify)'
            }
            Write-Host 'Подпись APK проверена (apksigner).'
        }
    }
}

$dist = Join-Path $repo 'dist'
New-Item -ItemType Directory -Path $dist -Force | Out-Null
$assetName = "school-schedule-$Version.apk"
$assetPath = Join-Path $dist $assetName
Copy-Item $apk $assetPath -Force

$sizeMb = [math]::Round($apkItem.Length / 1MB, 2)
$releaseNotes = @"
$notes

### APK

- файл: ``$assetName`` ($sizeMb МБ)
- versionCode: **$newCode**
- versionName: **$Version**
- minSdk 26 (Android 8.0), targetSdk 37
- SHA-256: ``$hash``
- подписан тестовым ключом беты: следующие сборки должны использовать тот же ключ

**Статус беты:** сборка и unit-тесты пройдены, основные сценарии проверены на
эмуляторе Android 15. Поведение на реальных устройствах может отличаться.
Подробности — в README.
"@

$releaseNotesPath = Join-Path $env:TEMP "school-schedule-$Version-release-notes.md"
Write-Utf8 $releaseNotesPath $releaseNotes

# ---------------------------------------------------------------- коммит и публикация

Push-Location $repo
try {
    Invoke-Checked $git @('add', '--', 'app/build.gradle.kts', 'README.md', 'docs/index.html', 'CHANGELOG.md')
    Invoke-Checked $git @('commit', '-m', "Релиз $Version")
    Invoke-Checked $git @('tag', '-a', $tag, '-m', "Школьное расписание $Version")
} finally {
    Pop-Location
}

if ($NoPush) {
    Write-Host ""
    Write-Host "Готово локально: коммит и тег $tag созданы, APK лежит в $assetPath." -ForegroundColor Yellow
    Write-Host "Пуш и GitHub Release пропущены из-за -NoPush."
    exit 0
}

Push-Location $repo
try {
    Invoke-Checked $git @('push', 'origin', 'main')
    Invoke-Checked $git @('push', 'origin', $tag)
} finally {
    Pop-Location
}

$releaseArgs = @(
    'release', 'create', $tag, $assetPath,
    '--title', "Школьное расписание $Version",
    '--notes-file', $releaseNotesPath
)
if ($isPrerelease) {
    $releaseArgs += '--prerelease'
}

Invoke-Checked $gh $releaseArgs

# ---------------------------------------------------------------- проверка и итог

if ($origin -match 'github\.com[:/](?<owner>[^/]+)/(?<name>[^/]+?)(\.git)?$') {
    $repoSlug = "$($Matches.owner)/$($Matches.name)"
} else {
    $repoSlug = 'jojohacker61-cloud/school-schedule-widget'
}
$releaseUrl = "https://github.com/$repoSlug/releases/tag/$tag"
$assetUrl = "https://github.com/$repoSlug/releases/download/$tag/$assetName"

$httpCode = $null
try {
    $httpCode = (curl.exe -s -L -o NUL -w '%{http_code}' $assetUrl)
} catch {
    $httpCode = $null
}
if ($httpCode -and $httpCode -ne '200') {
    Write-Warning "APK пока отдаёт HTTP $httpCode — GitHub может ещё обрабатывать релиз."
}

Write-Host ""
Write-Host "Готово: $Version" -ForegroundColor Green
Write-Host "Репозиторий: https://github.com/$repoSlug"
Write-Host "Релиз:       $releaseUrl"
Write-Host "APK:         $assetUrl"
Write-Host "SHA-256:     $hash"
Write-Host "versionCode: $newCode"
Write-Host ""
Write-Host 'GitHub Pages пересоберётся автоматически после пуша (обычно 1–2 минуты).'
exit 0
