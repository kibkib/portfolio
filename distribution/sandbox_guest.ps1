param([Parameter(Mandatory=$true)][string]$Config)
$ErrorActionPreference = 'Stop'
$cfg = Get-Content -LiteralPath $Config -Raw | ConvertFrom-Json
$out = $cfg.output
New-Item -ItemType Directory -Path $out -Force | Out-Null
Start-Transcript -LiteralPath "$out/guest.log" | Out-Null
$checks = [System.Collections.Generic.List[object]]::new()
function Check([string]$name, [bool]$ok) {
    $checks.Add(@{name=$name;passed=$ok})
    if (!$ok) { throw "Validation failed: $name" }
}
function RunInstaller([string]$path, [string]$arguments='/S') {
    $p = Start-Process -FilePath $path -ArgumentList $arguments -PassThru -Wait -WindowStyle Hidden
    return $p.ExitCode
}
function AssociationSnapshot {
    $data = [ordered]@{}
    foreach ($key in @('HKCU:\Software\Classes\.xml','HKCU:\Software\Classes\.portfolio','HKCU:\Software\Classes\.settings',
        'HKCU:\Software\Microsoft\Windows\CurrentVersion\Explorer\FileExts\.xml\UserChoice',
        'HKCU:\Software\Microsoft\Windows\CurrentVersion\Explorer\FileExts\.portfolio\UserChoice',
        'HKCU:\Software\Microsoft\Windows\CurrentVersion\Run','HKCU:\Environment')) {
        if (Test-Path -LiteralPath $key) {
            $item=Get-ItemProperty -LiteralPath $key | Select-Object * -ExcludeProperty PSPath,PSParentPath,PSChildName,PSDrive,PSProvider
            # Windows initializes an empty Run key on first desktop/app use.
            # Compare actual autostart entries, not absent versus empty key.
            if ($key.EndsWith('\Run') -and @($item.PSObject.Properties).Count -eq 0) { $data[$key]=$null }
            else { $data[$key] = ($item | ConvertTo-Json -Compress) }
        } else { $data[$key] = $null }
    }
    return ($data | ConvertTo-Json -Compress)
}
function StartPP([string]$exe,[string]$name) {
    $p=Start-Process -FilePath $exe -ArgumentList '-nl en -nosplash' -PassThru -RedirectStandardOutput "$out/$name.stdout.log" -RedirectStandardError "$out/$name.stderr.log"
    $expectedTitle=if($name -eq 'official'){'Portfolio Performance'}else{'Portfolio Performance Custom'}
    for ($i=0;$i -lt 90;$i++) {
        Start-Sleep -Seconds 1;$p.Refresh()
        if ($p.HasExited) { throw "$name exited before showing its main window" }
        if ($p.MainWindowHandle -ne 0 -and $p.MainWindowTitle.Contains($expectedTitle)) { return $p }
    }
    throw "$name main window did not appear"
}
function InspectJava($p,[string]$name) {
    $text = & 'C:\Inputs\tools\jdk\bin\jcmd.exe' $p.Id VM.system_properties 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0) { throw "jcmd failed for $name" }
    [IO.File]::WriteAllText("$out/$name.properties.txt",$text)
    return $text
}
function ClosePP($p) {
    if (!$p.HasExited) {
        $null=$p.CloseMainWindow()
        if (!$p.WaitForExit(30000)) { throw 'Application did not close cleanly' }
    }
}
try {
    Check 'isolated-user' ($env:USERNAME -eq 'WDAGUtilityAccount')
    $official="$env:LOCALAPPDATA\Programs\PortfolioPerformance"
    $custom="$env:LOCALAPPDATA\Programs\PortfolioPerformanceCustom"
    $officialWorkspace="$env:LOCALAPPDATA\PortfolioPerformance\workspace"
    $customWorkspace="$env:LOCALAPPDATA\PortfolioPerformanceCustom\workspace"
    $officialReg='HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\Portfolio Performance'
    $customReg='HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\Portfolio Performance Custom'
    Check 'fresh-profile' (!(Test-Path $official) -and !(Test-Path $custom))
    Check 'official-install' ((RunInstaller "$($cfg.input)/official-setup.exe") -eq 0)
    Check 'official-executable' (Test-Path "$official/PortfolioPerformance.exe")
    $officialHash=(Get-FileHash -LiteralPath "$official/PortfolioPerformance.exe").Hash
    $associations=AssociationSnapshot
    $associations | Set-Content "$out/shared-before-custom-install.json" -Encoding UTF8
    Check 'custom-install' ((RunInstaller "$($cfg.input)/custom-setup.exe") -eq 0)
    Check 'custom-executable' (Test-Path "$custom/PortfolioPerformanceCustom.exe")
    Check 'separate-install-dirs' ($official -ne $custom)
    Check 'custom-registry-version' ((Get-ItemProperty -LiteralPath $customReg).DisplayVersion -eq $cfg.release)
    Check 'official-registry-preserved' (Test-Path -LiteralPath $officialReg)
    $afterInstall=AssociationSnapshot
    $afterInstall | Set-Content "$out/shared-after-custom-install.json" -Encoding UTF8
    Check 'associations-and-shared-settings-unchanged' ($afterInstall -eq $associations)
    $menu=[Environment]::GetFolderPath('Programs')
    Check 'official-shortcut' (Test-Path "$menu/Portfolio Performance/Portfolio Performance.lnk")
    Check 'custom-shortcut' (Test-Path "$menu/Portfolio Performance Custom/Portfolio Performance Custom.lnk")
    $shell=New-Object -ComObject WScript.Shell
    Check 'custom-shortcut-target' ($shell.CreateShortcut("$menu/Portfolio Performance Custom/Portfolio Performance Custom.lnk").TargetPath -eq "$custom\PortfolioPerformanceCustom.exe")
    # Deliberately attempt the official target: must fail before changing it.
    Check 'official-target-refused' ((RunInstaller "$($cfg.input)/custom-setup.exe" "/S /D=$official") -ne 0)
    Check 'official-binary-preserved' ((Get-FileHash -LiteralPath "$official/PortfolioPerformance.exe").Hash -eq $officialHash)
    foreach ($entry in @(@{path=$officialWorkspace;value='official-fixture'},@{path=$customWorkspace;value='custom-fixture'})) {
        $prefs="$($entry.path)\.metadata\.plugins\org.eclipse.core.runtime\.settings"
        New-Item -ItemType Directory -Path $prefs -Force | Out-Null
        $file="$prefs/name.abuchen.portfolio.ui.prefs"
        $existing=if(Test-Path -LiteralPath $file){Get-Content -LiteralPath $file -Raw}else{"eclipse.preferences.version=1`n"}
        $existing=$existing -replace '(?m)^distribution\.isolation\.sentinel=.*\r?\n?', ''
        [IO.File]::WriteAllText($file,$existing.TrimEnd()+"`ndistribution.isolation.sentinel=$($entry.value)`n")
    }
    New-Item -ItemType Directory -Path 'C:\TestData' -Force | Out-Null
    Copy-Item -LiteralPath "$($cfg.input)/sample.xml" -Destination 'C:\TestData\custom-copy.xml'
    Copy-Item -LiteralPath "$($cfg.input)/sample.xml" -Destination 'C:\TestData\official-copy.xml'
    $sampleHash=(Get-FileHash -LiteralPath "$($cfg.input)/sample.xml").Hash
    $op=StartPP "$official/PortfolioPerformance.exe" 'official'
    $cp=StartPP "$custom/PortfolioPerformanceCustom.exe" 'custom'
    Start-Sleep -Seconds 5
    $officialProps=InspectJava $op 'official'
    $customProps=InspectJava $cp 'custom'
    Check 'custom-runtime-release' ($customProps.Contains("name.kibkib.portfolio.release=$($cfg.release)"))
    Check 'custom-updater-disabled' ($customProps.Contains('name.abuchen.portfolio.in-app-update=disable'))
    Check 'official-updater-unmodified' (!$officialProps.Contains('name.abuchen.portfolio.in-app-update=disable'))
    Check 'custom-runtime-workspace' ($customProps -match 'osgi.instance.area=.*PortfolioPerformanceCustom')
    Check 'official-runtime-workspace' (($officialProps -match 'osgi.instance.area=.*PortfolioPerformance/') -or ($officialProps -match 'osgi.instance.area=.*PortfolioPerformance\\'))
    Check 'custom-title' ($cp.MainWindowTitle.Contains('Portfolio Performance Custom') -and $cp.MainWindowTitle.Contains($cfg.release))
    Check 'running-custom-uninstall-refused' ((RunInstaller "$custom/uninstall.exe" "/S _?=$custom") -ne 0)
    Check 'running-custom-remains-installed' ((Test-Path "$custom/PortfolioPerformanceCustom.exe") -and (Test-Path $customReg))
    Check 'separate-preferences' ((Get-Content "$customWorkspace/.metadata/.plugins/org.eclipse.core.runtime/.settings/name.abuchen.portfolio.ui.prefs" -Raw).Contains('custom-fixture'))
    @{status='awaiting-ui';candidate=$cfg.candidate;release=$cfg.release;custom_pid=$cp.Id;official_pid=$op.Id;custom_title=$cp.MainWindowTitle;custom_workspace=$customWorkspace;official_workspace=$officialWorkspace;checks=$checks} | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath "$out/runtime.json" -Encoding UTF8
    # The agent performs the UI checks on public fixture copies, then supplies proof.
    for ($i=0;$i -lt 1800 -and !(Test-Path "$out/ui-proof.json");$i++) { Start-Sleep -Seconds 1 }
    if (!(Test-Path "$out/ui-proof.json")) { throw 'UI verification timed out' }
    $proof=Get-Content "$out/ui-proof.json" -Raw | ConvertFrom-Json
    Check 'ui-proof-matches-candidate' ($proof.candidate -eq $cfg.candidate -and $proof.status -eq 'passed')
    ClosePP $op
    Check 'official-uninstall' ((RunInstaller "$official/uninstall.exe" "/S _?=$official") -eq 0)
    Check 'custom-survives-official-uninstall' ((Test-Path "$custom/PortfolioPerformanceCustom.exe") -and (Test-Path $customReg))
    Check 'official-reinstall' ((RunInstaller "$($cfg.input)/official-setup.exe") -eq 0)
    ClosePP $cp
    $beforeUninstall=AssociationSnapshot
    $beforeUninstall | Set-Content "$out/shared-before-custom-uninstall.json" -Encoding UTF8
    Check 'custom-uninstall' ((RunInstaller "$custom/uninstall.exe" "/S _?=$custom") -eq 0)
    Check 'custom-uninstall-removed-key' (!(Test-Path $customReg))
    Check 'custom-uninstall-removed-executable' (!(Test-Path "$custom/PortfolioPerformanceCustom.exe"))
    Check 'custom-uninstall-removed-shortcuts' (!(Test-Path "$menu/Portfolio Performance Custom"))
    Check 'custom-workspace-retained' (Test-Path "$customWorkspace/.metadata/.plugins/org.eclipse.core.runtime/.settings/name.abuchen.portfolio.ui.prefs")
    Check 'portfolio-copy-retained' (Test-Path 'C:\TestData\custom-copy.xml')
    Check 'official-survives-custom-uninstall' ((Test-Path "$official/PortfolioPerformance.exe") -and (Test-Path $officialReg))
    $afterUninstall=AssociationSnapshot
    $afterUninstall | Set-Content "$out/shared-after-custom-uninstall.json" -Encoding UTF8
    Check 'custom-uninstall-shared-settings-unchanged' ($afterUninstall -eq $beforeUninstall)
    # Windows may invalidate its initial Edge UserChoice after the native file
    # picker is first used. Keep exact install/uninstall boundary checks above;
    # allow only removal (never replacement) of those pre-existing choices in
    # the whole-session comparison. Preserve the observed drift as evidence.
    $initialShared=$associations | ConvertFrom-Json
    $finalShared=$afterUninstall | ConvertFrom-Json
    $ambientChoiceRemoval=@()
    $stableShared=$true
    foreach($property in $initialShared.PSObject.Properties) {
        $finalValue=$finalShared.($property.Name)
        if($property.Value -ne $finalValue) {
            if($property.Name.EndsWith('\UserChoice') -and $null -ne $property.Value -and $null -eq $finalValue) {
                $ambientChoiceRemoval += $property.Name
            } else { $stableShared=$false }
        }
    }
    @{removed_initial_user_choices=$ambientChoiceRemoval;scope='Whole session includes Windows shell and official control operations; Custom boundaries are checked exactly.'} | ConvertTo-Json -Depth 5 | Set-Content "$out/ambient-association-drift.json" -Encoding UTF8
    Check 'shared-settings-no-replacement-or-custom-takeover' $stableShared
    Check 'source-fixture-untouched' ((Get-FileHash "$($cfg.input)/sample.xml").Hash -eq $sampleHash)
    # The minimal Sandbox image may omit the PowerShell Archive module.
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory("$($cfg.input)/custom.zip",'C:\Portable')
    $pp=StartPP 'C:\Portable\portfolio-custom\PortfolioPerformanceCustom.exe' 'portable'
    $portableProps=InspectJava $pp 'portable'
    Check 'portable-custom-runtime' ($portableProps.Contains("name.kibkib.portfolio.release=$($cfg.release)"))
    ClosePP $pp
    @{status='passed';candidate=$cfg.candidate;release=$cfg.release;checks=$checks;ui=$proof} | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath "$out/validation.json" -Encoding UTF8
} catch {
    @{status='failed';candidate=$cfg.candidate;error=$_.Exception.Message;checks=$checks} | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath "$out/validation.json" -Encoding UTF8
    throw
} finally { Stop-Transcript | Out-Null }
