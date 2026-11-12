# ============================================================
# Quick-Ship - V5 etape 4 : consommation des evenements par service-notification
# Prerequis : bases VIDES (redemarrer reseau, clients, expeditions, notification)
# Lancer depuis la racine : .\tests\v5-etape4.ps1
# ============================================================

$GW   = "http://localhost:8080"
$RMQ  = "http://localhost:15672/api"
$auth = @{ Authorization = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("quickship:quickship")) }
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
# Lecture JSON en UTF-8 (corrige l'affichage des accents sous PowerShell 5)
function LireJson($Url, $Headers = @{}) {
    $r = Invoke-WebRequest -Uri $Url -Headers $Headers -UseBasicParsing
    $donnees = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    $donnees   # renvoye depuis une variable : un tableau JSON donne bien N elements
}

# La file de test de l'etape 3 n'est plus utile
try { Invoke-RestMethod -Method Delete -Uri "$RMQ/queues/%2F/debug" -Headers $auth | Out-Null } catch { }

Write-Host "`n=== Scenario V4 ===" -ForegroundColor Cyan
& "$PSScriptRoot\scenario-v4.ps1"
Start-Sleep -Seconds 5

Write-Host "=== Notifications enregistrees ===" -ForegroundColor Cyan
$notifs = @(LireJson "$GW/service-notification/api/notifications")
$notifs | Sort-Object id | ForEach-Object {
    Write-Host ("  {0,2}  {1,-22} {2}" -f $_.id, $_.typeEvenement, $_.sujet)
}

Write-Host "`n=== Verifications ===" -ForegroundColor Cyan
Verifier "13 notifications enregistrees"            ($notifs.Count -eq 13) "(obtenu : $($notifs.Count))"
Verifier "3 notifications colis.cree"               (@($notifs | Where-Object typeEvenement -eq "colis.cree").Count -eq 3)
Verifier "1 notification colis.livre"               (@($notifs | Where-Object typeEvenement -eq "colis.livre").Count -eq 1)
Verifier "1 reclamation.acceptee, 1 rejetee"        ((@($notifs | Where-Object typeEvenement -eq "reclamation.acceptee").Count -eq 1) -and (@($notifs | Where-Object typeEvenement -eq "reclamation.rejetee").Count -eq 1))
Verifier "Email du client recupere par Feign"       (@($notifs | Where-Object destinataireEmail -ne "contact@atlastextile.ma").Count -eq 0)
Verifier "Nom du client : Atlas Textile"            ($notifs[0].destinataireNom -eq "Atlas Textile")
Verifier "Statut d'envoi NON_ENVOYEE (email : etape 5)" (@($notifs | Where-Object statutEnvoi -ne "NON_ENVOYEE").Count -eq 0)

$filtre = @(LireJson "$GW/service-notification/api/notifications?customerId=1")
Verifier "Filtre par client (customerId=1)"         ($filtre.Count -eq 13) "(obtenu : $($filtre.Count))"

$code = try { Invoke-WebRequest -Uri "$GW/service-notification/api/notifications/999" -UseBasicParsing | Out-Null; 200 }
        catch { [int]$_.Exception.Response.StatusCode }
Verifier "Notification 999 : 404"                   ($code -eq 404) "(obtenu : $code)"

$q1 = LireJson "$RMQ/queues/%2F/notification.colis" $auth
$q2 = LireJson "$RMQ/queues/%2F/notification.reclamations" $auth
$q3 = LireJson "$RMQ/queues/%2F/notification.dlq" $auth
Verifier "Files RabbitMQ videes (tout consomme)"    ($q1.messages -eq 0 -and $q2.messages -eq 0)
Verifier "Aucun message en erreur (DLQ vide)"       ($q3.messages -eq 0)

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow

Write-Host "`n=== Exemple : notification de livraison ===" -ForegroundColor Cyan
$livre = $notifs | Where-Object typeEvenement -eq "colis.livre" | Select-Object -First 1
Write-Host "A     : $($livre.destinataireNom) <$($livre.destinataireEmail)>"
Write-Host "Sujet : $($livre.sujet)"
Write-Host $livre.message