# ============================================================
# Quick-Ship - Scénario complet V4 (à lancer sur des bases VIDES)
# Redémarrer d'abord : service-reseau, service-clients, service-expeditions
# Puis : .\tests\scenario-v4.ps1 ; .\tests\etape7.ps1
# ============================================================

$GW = "http://localhost:8080"

function Envoyer($Method, $Url, $Body = $null) {
    $p = @{ Method = $Method; Uri = $Url; UseBasicParsing = $true }
    if ($Body) { $p.ContentType = "application/json; charset=utf-8"; $p.Body = [System.Text.Encoding]::UTF8.GetBytes($Body) }
    try { $r = Invoke-WebRequest @p; Write-Host "  $($r.StatusCode)  $Method $Url" -ForegroundColor Green }
    catch { Write-Host "  $([int]$_.Exception.Response.StatusCode)  $Method $Url" -ForegroundColor Red }
}

Write-Host "`n=== Préparation des données ===" -ForegroundColor Cyan
Envoyer POST "$GW/service-reseau/api/routes" '{"nom":"Casa-Tanger","villeDepart":"Casablanca","villeArrivee":"Tanger","dateDepart":"2026-11-20","dureeEstimee":4,"capaciteColis":3}'
Envoyer POST "$GW/service-clients/api/customers" '{"nom":"Atlas Textile","email":"contact@atlastextile.ma","plafondCredit":500}'
Envoyer POST "$GW/service-expeditions/api/shipments" '{"customerId":1,"destinataireNom":"Karim","adresseDestinataire":"Boulevard Pasteur, Tanger","poids":2,"routeId":1}'
Envoyer POST "$GW/service-expeditions/api/shipments" '{"customerId":1,"destinataireNom":"Nadia","adresseDestinataire":"Medina, Tanger","poids":1,"routeId":1}'
Envoyer POST "$GW/service-expeditions/api/shipments" '{"customerId":1,"destinataireNom":"Youssef Alami","adresseDestinataire":"12 rue de Fes, Tanger","poids":3,"routeId":1}'

Write-Host "`n=== Cycle de vie ===" -ForegroundColor Cyan
Envoyer POST "$GW/service-expeditions/api/shipments/1/depart"
Envoyer POST "$GW/service-expeditions/api/shipments/1/retour" '{"motif":"Destinataire absent"}'
Envoyer POST "$GW/service-expeditions/api/shipments/2/depart"
Envoyer POST "$GW/service-expeditions/api/shipments/2/perte" '{"motif":"Introuvable au depot"}'
Envoyer POST "$GW/service-expeditions/api/shipments/3/depart"
Envoyer POST "$GW/service-expeditions/api/shipments/3/livraison" '{"receptionnaire":"Youssef Alami"}'

Start-Sleep -Seconds 2   # laisse le temps aux réclamations automatiques (après commit)

Write-Host "`n=== Décisions sur les réclamations ===" -ForegroundColor Cyan
Envoyer POST "$GW/service-clients/api/claims/1/acceptation"
Envoyer POST "$GW/service-clients/api/claims/2/rejet"

Write-Host "`nScénario terminé : lancer maintenant .\tests\etape7.ps1`n" -ForegroundColor Yellow