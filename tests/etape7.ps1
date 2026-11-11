# ============================================================
# Quick-Ship - V4 étape 7 : consultation enrichie d'un colis
# Lancer depuis la racine : .\tests\etape7.ps1
# (suppose les données de l'étape 6 : colis 1 RETOUR, 2 PERDU, 3 LIVRE)
# ============================================================

$GW = "http://localhost:8080"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}

function Lire($Url) {
    try { Invoke-RestMethod -Uri $Url -Method Get }
    catch { $null }
}

Write-Host "`n=== Colis enrichi ===" -ForegroundColor Cyan

# Colis 1 : RETOUR, avec une réclamation acceptée
$d1 = Lire "$GW/service-expeditions/api/shipments/1/details"
Verifier "Colis 1 : details renvoyes"                     ($null -ne $d1)
Verifier "Colis 1 : statut RETOUR"                        ($d1.statut -eq "RETOUR")
Verifier "Colis 1 : expediteur Atlas Textile (Feign)"     ($d1.expediteur.nom -eq "Atlas Textile")
Verifier "Colis 1 : tournee Casablanca -> Tanger (Feign)" ($d1.tournee.villeArrivee -eq "Tanger")
Verifier "Colis 1 : 3 jalons (local)"                     ($d1.jalons.Count -eq 3) "(obtenu : $($d1.jalons.Count))"
Verifier "Colis 1 : 1 reclamation ACCEPTEE (Feign)"       ($d1.reclamations.Count -eq 1 -and $d1.reclamations[0].statut -eq "ACCEPTEE")
Verifier "Colis 1 : aucun avertissement"                  ($d1.avertissements.Count -eq 0)

# Colis 3 : LIVRE, sans réclamation, recherché par numéro de suivi
$numero = (Lire "$GW/service-expeditions/api/shipments/3").numeroSuivi
$d3 = Lire "$GW/service-expeditions/api/shipments/suivi/$numero/details"
Verifier "Colis 3 par numero de suivi ($numero)"          ($d3.id -eq 3)
Verifier "Colis 3 : statut LIVRE, sans reclamation"       ($d3.statut -eq "LIVRE" -and $d3.reclamations.Count -eq 0)
Verifier "Colis 3 : encours de l'expediteur = 35"         ($d3.expediteur.encours -eq 35)

# Colis inexistant
$code = try { Invoke-WebRequest -Uri "$GW/service-expeditions/api/shipments/99/details" -UseBasicParsing | Out-Null; 200 }
        catch { [int]$_.Exception.Response.StatusCode }
Verifier "Colis 99 : 404"                                 ($code -eq 404) "(obtenu : $code)"

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow

Write-Host "`n=== Exemple de reponse composee (colis 1) ===" -ForegroundColor Cyan
$d1 | ConvertTo-Json -Depth 5