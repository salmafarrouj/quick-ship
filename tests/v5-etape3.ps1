# ============================================================
# Quick-Ship - V5 étape 3 : vérifier les événements publiés dans RabbitMQ
# Prérequis : bases VIDES (redémarrer reseau, clients, expeditions)
# Lancer depuis la racine : .\tests\v5-etape3.ps1
# ============================================================

$RMQ  = "http://localhost:15672/api"
$auth = @{ Authorization = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("quickship:quickship")) }

function Rmq($Method, $Path, $Body = $null) {
    $p = @{ Method = $Method; Uri = "$RMQ$Path"; Headers = $auth; ContentType = "application/json" }
    if ($Body) { $p.Body = ($Body | ConvertTo-Json -Compress) }
    Invoke-RestMethod @p
}

Write-Host "`n=== File de test 'debug' abonnee a tout (#) ===" -ForegroundColor Cyan
try { Rmq DELETE "/queues/%2F/debug" | Out-Null } catch { }
Rmq PUT  "/exchanges/%2F/quickship.events" @{ type = "topic"; durable = $true } | Out-Null
Rmq PUT  "/queues/%2F/debug" @{ durable = $false } | Out-Null
Rmq POST "/bindings/%2F/e/quickship.events/q/debug" @{ routing_key = "#" } | Out-Null
Write-Host "  OK"

Write-Host "`n=== Scenario V4 (3 colis, cycle de vie, reclamations) ===" -ForegroundColor Cyan
& "$PSScriptRoot\scenario-v4.ps1"
Start-Sleep -Seconds 3

Write-Host "=== Messages recus dans RabbitMQ ===" -ForegroundColor Cyan
$messages = Rmq POST "/queues/%2F/debug/get" @{ count = 100; ackmode = "ack_requeue_false"; encoding = "auto" }
foreach ($m in $messages) {
    $e = $m.payload | ConvertFrom-Json
    $ref = if ($e.numeroSuivi) { $e.numeroSuivi } else { "reclamation $($e.claimId) (colis $($e.shipmentId))" }
    Write-Host ("  {0,-22} {1}" -f $m.routing_key, $ref)
}

$attendu = 13   # 3 crees + 3 departs + 1 livre + 1 retour + 1 perte + 2 reclamations ouvertes + 1 acceptee + 1 rejetee
$couleur = if ($messages.Count -eq $attendu) { "Green" } else { "Red" }
Write-Host ("`nResultat : {0} messages recus (attendu : {1})" -f $messages.Count, $attendu) -ForegroundColor $couleur

Write-Host "`n=== Exemple de message (JSON) ===" -ForegroundColor Cyan
if ($messages.Count -gt 0) { $messages[0].payload }