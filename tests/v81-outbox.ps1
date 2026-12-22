# ============================================================
# Quick-Ship - V8.1 : Transactional Outbox + Inbox (test de bout en bout)
# Prerequis : comme v8-saga.ps1 (docker compose, 7 topics, 7 applications demarrees)
# Lancer depuis la racine : .\tests\v81-outbox.ps1
# ATTENTION : la partie 3 arrete Kafka ~20 s puis le redemarre (docker stop / start).
# ============================================================

$GW = "http://localhost:8080"
$EXP = "$GW/service-expeditions/api/shipments"
$KAFKA = "quickship-kafka"
$BIN = "/opt/kafka/bin"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
function LireListe($Url) { @((Invoke-RestMethod $Url) | ForEach-Object { $_ }) }
function Poster($Url, $Corps, $Cle) {
    $h = @{}; if ($Cle) { $h["Idempotency-Key"] = $Cle }
    Invoke-RestMethod -Method Post -Uri $Url -ContentType "application/json" -Headers $h -Body ($Corps | ConvertTo-Json)
}
function Attendre($Id, $Statut, $Secondes) {
    $debut = Get-Date
    do { Start-Sleep -Seconds 2; try { $c = Invoke-RestMethod "$EXP/$Id" } catch { $c = $null } }
    while (($null -eq $c -or $c.statut -ne $Statut) -and ((Get-Date) - $debut).TotalSeconds -lt $Secondes)
    return $c
}
function Tournee($Id) { Invoke-RestMethod "$GW/service-reseau/api/routes/$Id" }
# Messages bruts d'un topic pour un numero de suivi : cle + texte JSON exact
function LireTopic($Topic, $Numero) {
    $lignes = docker exec $KAFKA $BIN/kafka-console-consumer.sh --bootstrap-server kafka:29092 --topic $Topic --from-beginning --property print.key=true --timeout-ms 6000 2>$null
    ,@($lignes | ForEach-Object {
        $p = $_ -split "`t", 2
        if ($p.Count -eq 2) { $j = $p[1] | ConvertFrom-Json; if ($j.colis.numeroSuivi -eq $Numero) { [pscustomobject]@{ Cle = $p[0]; Brut = $p[1]; Json = $j } } }
    })
}
# Re-publie un message deja vu (meme eventId) : simule une livraison en double
function Republier($Topic, $Message) {
    "$($Message.Cle)|$($Message.Brut)" | docker exec -i $KAFKA $BIN/kafka-console-producer.sh --bootstrap-server kafka:29092 --topic $Topic --property parse.key=true --property "key.separator=|" 2>$null
}

# ------------------------------------------------------------
Write-Host "`n=== 1. Scenario nominal (outbox : ecrit dans la transaction, envoye apres le commit) ===" -ForegroundColor Cyan
$n = Get-Random
$email = "client.v81.$n@example.com"
$client = Poster "$GW/service-clients/api/customers" @{ nom = "Client V81"; email = $email; plafondCredit = 1000 }
$date = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")
$tournee = Poster "$GW/service-reseau/api/routes" @{ nom = "Casa-Rabat V81"; villeDepart = "Casablanca"; villeArrivee = "Rabat"; dateDepart = $date; dureeEstimee = 2; capaciteColis = 5 }
$c1 = Poster $EXP @{ customerId = $client.id; destinataireNom = "Ahmed"; adresseDestinataire = "12 rue Hassan II, Rabat"; poids = 2; routeId = $tournee.id } "v81-a-$n"
$f1 = Attendre $c1.id "CONFIRME" 30
Write-Host "  Client $($client.id), tournee $($tournee.id), colis $($c1.numeroSuivi)"
Verifier "Colis 1 CONFIRME"                      ($f1.statut -eq "CONFIRME") "(obtenu : $($f1.statut))"
Verifier "1 place reservee"                      ((Tournee $tournee.id).colisReserves -eq 1)
Start-Sleep -Seconds 3
$notifs = LireListe "$GW/service-notification/api/notifications?customerId=$($client.id)"
Verifier "1 e-mail colis.confirme"               (@($notifs | Where-Object typeEvenement -eq "colis.confirme").Count -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 2. T-inbox : messages livres en double (meme eventId) ===" -ForegroundColor Cyan
$cree = LireTopic "colis.cree" $c1.numeroSuivi
$valide = LireTopic "colis.client.valide" $c1.numeroSuivi
$conf = LireTopic "colis.confirme" $c1.numeroSuivi
Verifier "Messages d'origine presents (cree, client.valide, confirme)" ($cree.Count -eq 1 -and $valide.Count -eq 1 -and $conf.Count -eq 1)
Republier "colis.cree" $cree[0]
Republier "colis.client.valide" $valide[0]
Republier "colis.confirme" $conf[0]
Write-Host "  3 doublons republies, attente 10 s..."
Start-Sleep -Seconds 10
Verifier "colis.cree en double : service-clients ne revalide pas (client.valide = 1 original + 1 doublon, pas de 3e)" ((LireTopic "colis.client.valide" $c1.numeroSuivi).Count -eq 2)
Verifier "client.valide en double : service-reseau ne reserve pas 2 fois" ((Tournee $tournee.id).colisReserves -eq 1)
Verifier "Toujours 1 seul colis.place.reservee"  ((LireTopic "colis.place.reservee" $c1.numeroSuivi).Count -eq 1)
$notifs = LireListe "$GW/service-notification/api/notifications?customerId=$($client.id)"
Verifier "colis.confirme en double : pas de 2e e-mail" (@($notifs | Where-Object typeEvenement -eq "colis.confirme").Count -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 3. T-reprise : Kafka arrete pendant la creation ===" -ForegroundColor Cyan
docker stop $KAFKA | Out-Null
Write-Host "  Kafka arrete. POST d'un colis (reponse en ~5 s, le temps que l'envoi immediat abandonne)..."
$c2 = Poster $EXP @{ customerId = $client.id; destinataireNom = "Sara"; adresseDestinataire = "5 avenue Fal Ould Oumeir, Rabat"; poids = 1; routeId = $tournee.id } "v81-b-$n"
Verifier "POST accepte malgre Kafka arrete (EN_ATTENTE_CLIENT)" ($c2.statut -eq "EN_ATTENTE_CLIENT")
Start-Sleep -Seconds 15
Verifier "Toujours EN_ATTENTE_CLIENT (evenement garde dans l'outbox)" ((Invoke-RestMethod "$EXP/$($c2.id)").statut -eq "EN_ATTENTE_CLIENT")
docker start $KAFKA | Out-Null
Write-Host "  Kafka redemarre : le relais doit renvoyer l'evenement (max 120 s)..."
$f2 = Attendre $c2.id "CONFIRME" 120
Verifier "Colis 2 CONFIRME apres le retour de Kafka (relais de l'outbox)" ($f2.statut -eq "CONFIRME") "(obtenu : $($f2.statut))"
Verifier "2 places reservees"                    ((Tournee $tournee.id).colisReserves -eq 2)
Start-Sleep -Seconds 3
$m2 = LireTopic "colis.cree" $c2.numeroSuivi
Write-Host "  colis.cree du colis 2 : $($m2.Count) message(s) dans le topic"
Verifier "colis.cree publie au moins une fois, toujours avec le meme eventId" ($m2.Count -ge 1 -and @($m2 | ForEach-Object { $_.Json.eventId } | Select-Object -Unique).Count -eq 1)
Verifier "Un seul client.valide pour le colis 2 (l'inbox absorbe un eventuel doublon)" ((LireTopic "colis.client.valide" $c2.numeroSuivi).Count -eq 1)

Write-Host "`n=== RESULTAT : $script:ok OK / $script:ko KO ===`n" -ForegroundColor Yellow
