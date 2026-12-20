# ============================================================
# Quick-Ship - V7 : migration RabbitMQ -> Kafka (test de bout en bout)
# Prerequis : docker compose up -d (Kafka + Kafka UI + Mailpit), topics crees,
#             Eureka, Config, les 4 services et la Gateway demarres
# Lancer depuis la racine : .\tests\v7-kafka.ps1
# ============================================================

$GW = "http://localhost:8080"
$KAFKA = "quickship-kafka"
$BIN = "/opt/kafka/bin"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
# Invoke-RestMethod renvoie un tableau JSON comme UN seul objet (PowerShell 5) :
# le passer dans un pipeline le deroule en elements separes.
function LireListe($Url) { @((Invoke-RestMethod $Url) | ForEach-Object { $_ }) }
function Poster($Url, $Corps) {
    if ($null -eq $Corps) { return Invoke-RestMethod -Method Post -Uri $Url }
    Invoke-RestMethod -Method Post -Uri $Url -ContentType "application/json" -Body ($Corps | ConvertTo-Json)
}

# ------------------------------------------------------------
Write-Host "`n=== 1. Infrastructure Kafka ===" -ForegroundColor Cyan
$topics = docker exec $KAFKA $BIN/kafka-topics.sh --bootstrap-server kafka:29092 --list 2>$null
Verifier "Topic quickship.colis.events existe"        ($topics -contains "quickship.colis.events")
Verifier "Topic quickship.reclamations.events existe" ($topics -contains "quickship.reclamations.events")
Verifier "Aucun topic RabbitMQ / auto-cree inattendu" (@($topics | Where-Object { $_ -notmatch "^(quickship\.|__)" }).Count -eq 0)
foreach ($t in "quickship.colis.events", "quickship.reclamations.events") {
    $desc = docker exec $KAFKA $BIN/kafka-topics.sh --bootstrap-server kafka:29092 --describe --topic $t 2>$null
    Verifier "$t : 3 partitions" ((@($desc | Select-String "PartitionCount: 3")).Count -eq 1)
}

# ------------------------------------------------------------
Write-Host "`n=== 2. Scenario : 2 colis, dont 1 retourne (reclamation automatique) ===" -ForegroundColor Cyan
$email = "client.v7.$(Get-Random)@example.com"
$client = Poster "$GW/service-clients/api/customers" @{ nom = "Client V7"; email = $email; plafondCredit = 1000 }
$date = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")
$tournee = Poster "$GW/service-reseau/api/routes" @{ nom = "Casa-Rabat V7"; villeDepart = "Casablanca"; villeArrivee = "Rabat"; dateDepart = $date; dureeEstimee = 2; capaciteColis = 10 }

$colis1 = Poster "$GW/service-expeditions/api/shipments" @{ customerId = $client.id; destinataireNom = "Ahmed"; adresseDestinataire = "12 rue Hassan II, Rabat"; poids = 2; routeId = $tournee.id }
Poster "$GW/service-expeditions/api/shipments/$($colis1.id)/depart" $null | Out-Null
$livre = Poster "$GW/service-expeditions/api/shipments/$($colis1.id)/livraison" @{ receptionnaire = "Ahmed" }

$colis2 = Poster "$GW/service-expeditions/api/shipments" @{ customerId = $client.id; destinataireNom = "Sara"; adresseDestinataire = "5 avenue Fal Ould Oumeir, Rabat"; poids = 1; routeId = $tournee.id }
Poster "$GW/service-expeditions/api/shipments/$($colis2.id)/depart" $null | Out-Null
$retour = Poster "$GW/service-expeditions/api/shipments/$($colis2.id)/retour" @{ motif = "Destinataire absent" }

Write-Host "  Client $($client.id) ($email), colis $($colis1.numeroSuivi) et $($colis2.numeroSuivi)"
Verifier "Colis 1 LIVRE"   ($livre.statut -eq "LIVRE")
Verifier "Colis 2 RETOUR"  ($retour.statut -eq "RETOUR")

# ------------------------------------------------------------
Write-Host "`n=== 3. Consommation par service-notification (max 60 s) ===" -ForegroundColor Cyan
$debut = Get-Date
do {
    Start-Sleep -Seconds 3
    $notifs = LireListe "$GW/service-notification/api/notifications?customerId=$($client.id)"
    Write-Host ("  {0}/7 notifications..." -f $notifs.Count)
} while ($notifs.Count -lt 7 -and ((Get-Date) - $debut).TotalSeconds -lt 60)

$notifs | Sort-Object id | ForEach-Object {
    Write-Host ("  {0,-20} {1,-22} {2}" -f $_.typeEvenement, $_.reference, $_.statutEnvoi)
}
$types = @($notifs | ForEach-Object typeEvenement)
Verifier "7 notifications recues"               ($notifs.Count -eq 7) "(obtenu : $($notifs.Count))"
Verifier "7 emails ENVOYEE"                     (@($notifs | Where-Object statutEnvoi -eq "ENVOYEE").Count -eq 7)
foreach ($t in "colis.cree", "colis.depart", "colis.livre", "colis.retour") {
    Verifier "Evenement $t consomme"            ($types -contains $t)
}
Verifier "Evenement reclamation.ouverte consomme (2e topic, service-clients)" ($types -contains "reclamation.ouverte")

# ------------------------------------------------------------
Write-Host "`n=== 4. Emails recus dans Mailpit ===" -ForegroundColor Cyan
$boite = Invoke-RestMethod "http://localhost:8025/api/v1/messages?limit=500"
$recus = @($boite.messages | ForEach-Object { $_ } | Where-Object { @($_.To | ForEach-Object { $_.Address }) -contains $email })
Write-Host "  $($recus.Count) email(s) pour $email (sur $($boite.total) dans la boite)"
Verifier "7 emails dans Mailpit pour $email" ($recus.Count -eq 7) "(obtenu : $($recus.Count))"

# ------------------------------------------------------------
Write-Host "`n=== 5. Ordre par partition (cle = shipmentId) ===" -ForegroundColor Cyan
$lignes = docker exec $KAFKA $BIN/kafka-console-consumer.sh --bootstrap-server kafka:29092 --topic quickship.colis.events --from-beginning --property print.key=true --property print.partition=true --timeout-ms 8000 2>$null
$msgsColis1 = @($lignes | ForEach-Object {
    $p = $_ -split "`t", 3
    if ($p.Count -eq 3) {
        $ev = $p[2] | ConvertFrom-Json
        # Filtre sur le numero de suivi (unique) : les ids H2 recommencent a 1 a chaque redemarrage
        if ($ev.numeroSuivi -eq $colis1.numeroSuivi) {
            [pscustomobject]@{ Partition = $p[0]; Cle = $p[1]; Evenement = $ev }
        }
    }
})
$msgsColis1 | ForEach-Object { Write-Host ("  {0}  cle={1}  type={2}  eventVersion={3}" -f $_.Partition, $_.Cle, $_.Evenement.type, $_.Evenement.eventVersion) }
Verifier "3 messages pour le colis $($colis1.numeroSuivi)" ($msgsColis1.Count -eq 3) "(obtenu : $($msgsColis1.Count))"
Verifier "Cle Kafka = shipmentId ($($colis1.id))"         (@($msgsColis1 | Where-Object { $_.Cle -eq "$($colis1.id)" }).Count -eq 3)
Verifier "Tous dans la meme partition"                     (@($msgsColis1.Partition | Select-Object -Unique).Count -eq 1)
Verifier "Dans l'ordre CREE -> DEPART -> LIVRE"            (($msgsColis1.Evenement.type -join ",") -eq "CREE,DEPART,LIVRE")
Verifier "Contrat versionne (eventId, eventVersion=1, occurredAt)" (@($msgsColis1 | Where-Object { $_.Evenement.eventId -and $_.Evenement.eventVersion -eq 1 -and $_.Evenement.occurredAt }).Count -eq 3)

# ------------------------------------------------------------
Write-Host "`n=== 6. Groupe de consommateurs ===" -ForegroundColor Cyan
$groupe = docker exec $KAFKA $BIN/kafka-consumer-groups.sh --bootstrap-server kafka:29092 --describe --group notification-service-group 2>$null
$partitions = @($groupe | Where-Object { $_ -match "^notification-service-group\s" } | ForEach-Object {
    $c = $_ -split "\s+"
    [pscustomobject]@{ Topic = $c[1]; Partition = $c[2]; Lag = $c[5] }
})
$partitions | ForEach-Object { Write-Host ("  {0,-30} partition {1}  lag {2}" -f $_.Topic, $_.Partition, $_.Lag) }
Verifier "Le groupe lit les 6 partitions"  ($partitions.Count -eq 6) "(obtenu : $($partitions.Count))"
Verifier "Lag = 0 partout (tout est lu)"   (@($partitions | Where-Object { $_.Lag -ne "0" -and $_.Lag -ne "-" }).Count -eq 0)

Write-Host "`n=== RESULTAT : $script:ok OK / $script:ko KO ===`n" -ForegroundColor Yellow