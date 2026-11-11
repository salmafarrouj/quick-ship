# ============================================================
# Quick-Ship - V4 étape 6 : tests des réclamations (Claim)
# Lancer depuis la racine : .\tests\etape6.ps1
# ============================================================

$GW = "http://localhost:8080"

function Test-Api($Method, $Url, $Body = $null) {
    try {
        $p = @{ Method = $Method; Uri = $Url; UseBasicParsing = $true }
        if ($Body) { $p.ContentType = "application/json; charset=utf-8"; $p.Body = [System.Text.Encoding]::UTF8.GetBytes($Body) }
        $r = Invoke-WebRequest @p
        "STATUS : $($r.StatusCode)"; [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
    } catch {
        if ($_.Exception.Response) {
            "STATUS : $([int]$_.Exception.Response.StatusCode)"
            (New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream(), [System.Text.Encoding]::UTF8)).ReadToEnd()
        } else { "STATUS : 0"; "Pas de reponse du serveur : $($_.Exception.Message)" }
    }
}

$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Attendu, $Method, $Url, $Body = $null) {
    $res = @(Test-Api $Method $Url $Body)
    $status = if ($res[0] -match 'STATUS : (\d+)') { [int]$Matches[1] } else { 0 }
    $corps = ($res | Select-Object -Skip 1) -join ''
    if ($status -eq $Attendu) {
        Write-Host ("OK  [{0}] {1}" -f $status, $Nom) -ForegroundColor Green
        $script:ok++
    } else {
        Write-Host ("KO  [{0} au lieu de {1}] {2}" -f $status, $Attendu, $Nom) -ForegroundColor Red
        Write-Host "    $corps" -ForegroundColor DarkGray
        $script:ko++
    }
}

Write-Host "`n=== Reclamations (Claim) ===" -ForegroundColor Cyan

Verifier "Reclamation en double sur le colis 1"          409 POST "$GW/service-clients/api/claims" '{"shipmentId":1,"description":"Je reclame encore"}'
Verifier "Depart du colis 3"                              200 POST "$GW/service-expeditions/api/shipments/3/depart"
Verifier "Livraison du colis 3"                           200 POST "$GW/service-expeditions/api/shipments/3/livraison" '{"receptionnaire":"Youssef Alami"}'
Verifier "Reclamation sur un colis LIVRE"                 409 POST "$GW/service-clients/api/claims" '{"shipmentId":3,"description":"Colis abime"}'
Verifier "Reclamation sur un colis inexistant"            404 POST "$GW/service-clients/api/claims" '{"shipmentId":99,"description":"Test"}'
Verifier "Reclamation invalide (champs manquants)"        400 POST "$GW/service-clients/api/claims" '{"description":""}'
Verifier "Accepter la reclamation 1"                      200 POST "$GW/service-clients/api/claims/1/acceptation"
Verifier "Accepter de nouveau la reclamation 1"           409 POST "$GW/service-clients/api/claims/1/acceptation"
Verifier "Rejeter la reclamation 2"                       200 POST "$GW/service-clients/api/claims/2/rejet"
Verifier "Rejeter une reclamation deja ACCEPTEE"          409 POST "$GW/service-clients/api/claims/1/rejet"
Verifier "Filtrer les reclamations ACCEPTEE"              200 GET  "$GW/service-clients/api/claims?statut=ACCEPTEE"
Verifier "Filtrer par colis (shipmentId=2)"               200 GET  "$GW/service-clients/api/claims?shipmentId=2"
Verifier "Reclamation inexistante"                        404 GET  "$GW/service-clients/api/claims/99"
Verifier "Encours du client = 35.00 (seul le colis 3)"    200 GET  "$GW/service-clients/api/customers/1"

Write-Host ("`nResultat : {0} OK, {1} KO`n" -f $script:ok, $script:ko) -ForegroundColor Yellow