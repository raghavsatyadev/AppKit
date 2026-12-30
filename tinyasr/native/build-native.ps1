<#
.SYNOPSIS
  Builds tinyasr_jni for Windows x64 and Android (armeabi-v7a, arm64-v8a, x86_64) and copies the
  libraries into the module. Gradle never runs this: the binaries are committed.

.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tinyasr\native\build-native.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tinyasr\native\build-native.ps1 -Only win-x64

.NOTES
  Needs git, rustup, the MSVC build tools and an Android NDK. To move to a newer tinyasr, change $Rev
  here and in Cargo.toml's comment and ../NOTICE.
#>
param(
  [string]$Ndk = $env:ANDROID_NDK_HOME,
  [ValidateSet('armeabi-v7a', 'arm64-v8a', 'x86_64', 'win-x64')]
  [string[]]$Only = @('armeabi-v7a', 'arm64-v8a', 'x86_64', 'win-x64')
)

$ErrorActionPreference = 'Stop'
$Rev = 'c2e03f26442ab2e4b9e14c3919a85eede2f86d84'
$Repo = 'https://github.com/dkaraush/tinyasr.git'
$MinSdk = 24 # gradle/libs.versions.toml minSdk

$native = $PSScriptRoot
$module = Split-Path $native -Parent
$tmp = Join-Path (Split-Path $module -Parent) 'tmp'
$source = Join-Path $tmp 'tinyasr-src'
$target = Join-Path $tmp 'tinyasr-target'

function Invoke-Native {
  param([string]$Exe, [string[]]$Arguments)
  # Native tools write progress to stderr; only the exit code decides.
  $ErrorActionPreference = 'Continue'
  & $Exe @Arguments
  if ($LASTEXITCODE -ne 0) { throw "$Exe $($Arguments -join ' ') failed with exit code $LASTEXITCODE" }
}

# Only the sources of the pinned revision: the repository also holds about 2 GB of models.
function Get-TinyAsrSource {
  if (-not (Test-Path (Join-Path $source '.git'))) {
    New-Item -ItemType Directory -Force $source | Out-Null
    Invoke-Native git @('-C', $source, 'init', '-q')
    Invoke-Native git @('-C', $source, 'remote', 'add', 'origin', $Repo)
  }
  Invoke-Native git @('-C', $source, 'sparse-checkout', 'set', '--no-cone', '/src/', '/include/', '/Cargo.toml', '/LICENSE', '/README.md')
  Invoke-Native git @('-C', $source, 'fetch', '-q', '--depth', '1', '--filter=blob:none', 'origin', $Rev)
  Invoke-Native git @('-C', $source, 'checkout', '-q', '--detach', $Rev)
  $dirty = & git -C $source status --porcelain
  if ($dirty) { throw "$source has local changes: $dirty" }
}

function Find-Ndk {
  if ($Ndk) { return $Ndk }
  $roots = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk")
  foreach ($root in $roots) {
    if (-not $root) { continue }
    $dir = Join-Path $root 'ndk\27.1.12297006'
    if (Test-Path $dir) { return $dir }
  }
  throw 'NDK 27.1.12297006 not found: pass -Ndk <path>'
}

$pageSize16k = '-C link-arg=-Wl,-z,max-page-size=16384'
$targets = @{
  # NEON is the NDK's own default for this ABI; tinyasr's assembly needs it.
  'armeabi-v7a' = @{ Triple = 'armv7-linux-androideabi'; Clang = "armv7a-linux-androideabi$MinSdk"; Flags = '-C target-feature=+neon' }
  'arm64-v8a'   = @{ Triple = 'aarch64-linux-android'; Clang = "aarch64-linux-android$MinSdk"; Flags = $pageSize16k }
  'x86_64'      = @{ Triple = 'x86_64-linux-android'; Clang = "x86_64-linux-android$MinSdk"; Flags = $pageSize16k }
  # Static CRT: users need no Visual C++ runtime.
  'win-x64'     = @{ Triple = 'x86_64-pc-windows-msvc'; Clang = $null; Flags = '-C target-feature=+crt-static' }
}

Get-TinyAsrSource
$env:CARGO_TARGET_DIR = $target
# Keep the builder's home directory out of the binaries (panic messages carry source paths).
$cargoHome = if ($env:CARGO_HOME) { $env:CARGO_HOME } else { Join-Path $env:USERPROFILE '.cargo' }
$remap = "--remap-path-prefix=$cargoHome=cargo --remap-path-prefix=$source=tinyasr"

# One cargo call for all targets, so they compile in parallel.
$cargoArgs = @('build', '-q', '--release', '--manifest-path', (Join-Path $native 'Cargo.toml'))
Invoke-Native rustup (@('target', 'add') + @($Only | ForEach-Object { $targets[$_].Triple }))
foreach ($abi in $Only) {
  $t = $targets[$abi]
  $key = $t.Triple.ToUpper().Replace('-', '_')
  Set-Item "env:CARGO_TARGET_${key}_RUSTFLAGS" "$($t.Flags) $remap"
  if ($t.Clang) {
    $bin = Join-Path (Find-Ndk) 'toolchains\llvm\prebuilt\windows-x86_64\bin'
    $linker = Join-Path $bin "$($t.Clang)-clang.cmd"
    if (-not (Test-Path $linker)) { throw "Missing linker $linker" }
    Set-Item "env:CARGO_TARGET_${key}_LINKER" $linker
  }
  $cargoArgs += @('--target', $t.Triple)
}
Invoke-Native cargo $cargoArgs

foreach ($abi in $Only) {
  $t = $targets[$abi]
  if ($t.Clang) {
    $file = 'libtinyasr_jni.so'
    $out = Join-Path $module "src\androidMain\jniLibs\$abi"
  } else {
    $file = 'tinyasr_jni.dll'
    $out = Join-Path $module "src\jvmMain\resources\native\$abi"
  }
  New-Item -ItemType Directory -Force $out | Out-Null
  Copy-Item (Join-Path $target "$($t.Triple)\release\$file") $out -Force
  if ($t.Flags -eq $pageSize16k) {
    $loads = & (Join-Path $bin 'llvm-readelf.exe') -lW (Join-Path $out $file) | Where-Object { $_ -match '^\s*LOAD' }
    if (-not $loads -or ($loads | Where-Object { $_ -notmatch '0x4000\s*$' })) { throw "$abi is not 16 KB aligned:`n$($loads -join "`n")" }
  }
}

Get-ChildItem (Join-Path $module 'src') -Recurse -Include 'tinyasr_jni.dll', 'libtinyasr_jni.so' |
  ForEach-Object { '{0,10:N0} bytes  {1}' -f $_.Length, $_.FullName.Substring($module.Length + 1) }
