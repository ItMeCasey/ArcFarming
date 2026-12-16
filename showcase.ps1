# Opens a fresh creative world with every Arc Farming machine set up and working.
$env:ARCFARMING_SHOWCASE = '1'
$slot = ($env:USERPROFILE -replace '\\', '/') + '/.claude/tools/gradle-slot.sh'
Push-Location "$PSScriptRoot\neoforge-26.3"
try { & "$env:ProgramFiles\Git\bin\bash.exe" $slot ./gradlew runClient -PdevTools --no-daemon }
finally { Pop-Location; Remove-Item Env:ARCFARMING_SHOWCASE }
