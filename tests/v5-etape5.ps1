# ============================================================
# Quick-Ship - V5 etape 5 : envoi reel des emails
# Prerequis : bases VIDES, service-notification lance avec MAIL_ACTIF=true
# Lancer depuis la racine : .\tests\v5-etape5.ps1
# ============================================================

$GW = "http://localhost:8080"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
function LireJson($Url) {
    $r = Invoke-WebRequest -Uri $Url -UseBasicParsing
    $donnees = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    $donnees
}

Write-Host "`n=== Scenario V4 ===" -ForegroundColor Cyan
& "$PSScriptRoot\scenario-v4.ps1"

Write-Host "=== Attente de l'envoi des 13 emails (max 90 s) ===" -ForegroundColor Cyan
$debut = Get-Date
do {
    Start-Sleep -Seconds 3
    $notifs = @(LireJson "$GW/service-notification/api/notifications")
    $traitees = @($notifs | Where-Object statutEnvoi -ne "NON_ENVOYEE").Count
    Write-Host ("  {0}/13 notifications traitees..." -f $traitees)
} while (($notifs.Count -lt 13 -or $traitees -lt 13) -and ((Get-Date) - $debut).TotalSeconds -lt 90)

Write-Host "`n=== Etat des envois ===" -ForegroundColor Cyan
$notifs | Sort-Object id | ForEach-Object {
    $couleur = switch ($_.statutEnvoi) { "ENVOYEE" { "Green" } "ECHEC" { "Red" } default { "Yellow" } }
    Write-Host ("  {0,2}  {1,-12} {2}" -f $_.id, $_.statutEnvoi, $_.sujet) -ForegroundColor $couleur
}

Write-Host "`n=== Verifications ===" -ForegroundColor Cyan
Verifier "13 notifications"                  ($notifs.Count -eq 13) "(obtenu : $($notifs.Count))"
Verifier "13 emails ENVOYEE"                 (@($notifs | Where-Object statutEnvoi -eq "ENVOYEE").Count -eq 13)
Verifier "Aucun ECHEC"                       (@($notifs | Where-Object statutEnvoi -eq "ECHEC").Count -eq 0)
Verifier "Date d'envoi renseignee"           (@($notifs | Where-Object { $_.statutEnvoi -eq "ENVOYEE" -and -not $_.dateEnvoi }).Count -eq 0)

$echecs = @($notifs | Where-Object statutEnvoi -eq "ECHEC")
if ($echecs.Count -gt 0) { Write-Host "`nRaison de l'echec : $($echecs[0].erreur)" -ForegroundColor Red }

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow
Write-Host "Verifie ta boite Gmail : 13 emails 'Quick-Ship - ...'`n" -ForegroundColor Cyan