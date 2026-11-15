# ============================================================
# Quick-Ship - V6 etape 1 : Resilience4j en place, aucune regression
# Prerequis : bases VIDES (redemarrer reseau, clients, expeditions)
# Lancer depuis la racine : .\tests\v6-etape1.ps1
# ============================================================

$GW = "http://localhost:8080"
$EXP = "$GW/service-expeditions/api"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
function Code($Method, $Url, $Body = $null) {
    $p = @{ Method = $Method; Uri = $Url; UseBasicParsing = $true }
    if ($Body) { $p.ContentType = "application/json; charset=utf-8"; $p.Body = [Text.Encoding]::UTF8.GetBytes($Body) }
    try { (Invoke-WebRequest @p).StatusCode } catch { [int]$_.Exception.Response.StatusCode }
}
function LireJson($Url) {
    $r = Invoke-WebRequest -Uri $Url -UseBasicParsing
    $donnees = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    $donnees
}

Write-Host "`n=== Scenario V4 (non-regression) ===" -ForegroundColor Cyan
& "$PSScriptRoot\scenario-v4.ps1"
Start-Sleep -Seconds 2

Write-Host "=== Verifications ===" -ForegroundColor Cyan
$d1 = LireJson "$EXP/shipments/1/details"
Verifier "Colis 1 enrichi : tournee + expediteur, sans avertissement" ($d1.tournee.villeArrivee -eq "Tanger" -and $d1.expediteur.nom -eq "Atlas Textile" -and $d1.avertissements.Count -eq 0)

# Erreurs metier : elles doivent rester des 404 / 409 (et ne pas ouvrir le circuit)
for ($i = 1; $i -le 4; $i++) {
    $c404 = Code POST "$EXP/shipments" '{"customerId":1,"destinataireNom":"Test","adresseDestinataire":"Rue 1, Tanger","poids":1,"routeId":99}'
}
Verifier "Tournee 99 : 404 (meme repete 4 fois)"     ($c404 -eq 404) "(obtenu : $c404)"
$c409 = Code POST "$EXP/shipments" '{"customerId":1,"destinataireNom":"Test","adresseDestinataire":"Rue 1, Rabat","poids":1,"routeId":1}'
Verifier "Adresse hors ville d'arrivee : 409"        ($c409 -eq 409) "(obtenu : $c409)"
$c404c = Code POST "$EXP/shipments" '{"customerId":99,"destinataireNom":"Test","adresseDestinataire":"Rue 1, Tanger","poids":1,"routeId":1}'
Verifier "Client 99 : 404"                           ($c404c -eq 404) "(obtenu : $c404c)"
$c400 = Code POST "$EXP/shipments" '{"customerId":1,"destinataireNom":"Test","adresseDestinataire":"Rue 1, Tanger","poids":0,"routeId":1}'
Verifier "Poids 0 : 400"                             ($c400 -eq 400) "(obtenu : $c400)"

$circuits = @(LireJson "$EXP/resilience/circuits")
Verifier "Circuits crees pour les appels Feign"      ($circuits.Count -ge 4) "(obtenu : $($circuits.Count))"
Verifier "Circuit RouteClientfindByIdLong present"   (@($circuits | Where-Object nom -eq "RouteClientfindByIdLong").Count -eq 1)
Verifier "Tous les circuits CLOSED (404/409 ignores)" (@($circuits | Where-Object etat -ne "CLOSED").Count -eq 0)

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow

Write-Host "`n=== Etat des circuits ===" -ForegroundColor Cyan
$circuits | Format-Table nom, etat, appelsReussis, appelsEnEchec, appelsBloques -AutoSize