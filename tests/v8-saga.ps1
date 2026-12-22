# ============================================================
# Quick-Ship - V8.0 : saga choregraphiee de creation d'un colis (test de bout en bout)
# Prerequis : docker compose up -d, les 7 topics colis.* crees,
#             Eureka, Config, les 4 services et la Gateway demarres
# Lancer depuis la racine : .\tests\v8-saga.ps1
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
function Poster($Url, $Corps) {
    Invoke-RestMethod -Method Post -Uri $Url -ContentType "application/json" -Body ($Corps | ConvertTo-Json)
}
# POST d'un colis : renvoie le code HTTP, les en-tetes et le corps
function PosterColis($Corps, $Cle) {
    $r = Invoke-WebRequest -UseBasicParsing -Method Post -Uri $EXP -ContentType "application/json; charset=utf-8" `
        -Headers @{ "Idempotency-Key" = $Cle } -Body ([Text.Encoding]::UTF8.GetBytes(($Corps | ConvertTo-Json)))
    [pscustomobject]@{ Code = [int]$r.StatusCode; Location = $r.Headers["Location"]; Replay = $r.Headers["Idempotent-Replay"]; Colis = ($r.Content | ConvertFrom-Json) }
}
# Attend qu'un colis quitte les statuts d'attente de la saga (max 30 s)
function AttendreFinSaga($Id) {
    $debut = Get-Date
    do {
        Start-Sleep -Seconds 1
        $c = Invoke-RestMethod "$EXP/$Id"
    } while ($c.statut -like "EN_ATTENTE_*" -and ((Get-Date) - $debut).TotalSeconds -lt 30)
    return $c
}
function Tournee($Id) { Invoke-RestMethod "$GW/service-reseau/api/routes/$Id" }

# ------------------------------------------------------------
Write-Host "`n=== 1. Les 7 topics de la saga ===" -ForegroundColor Cyan
$topics = docker exec $KAFKA $BIN/kafka-topics.sh --bootstrap-server kafka:29092 --list 2>$null
$attendus = "colis.cree","colis.client.valide","colis.client.refuse","colis.place.reservee","colis.place.refusee","colis.confirme","colis.annule"
Verifier "Les 7 topics existent" (@($attendus | Where-Object { $topics -contains $_ }).Count -eq 7)
$desc = docker exec $KAFKA $BIN/kafka-topics.sh --bootstrap-server kafka:29092 --describe --topic colis.cree 2>$null
Verifier "colis.cree : 3 partitions" ((@($desc | Select-String "PartitionCount: 3")).Count -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 2. Scenario nominal : 202, puis CONFIRME par la saga ===" -ForegroundColor Cyan
$n = Get-Random
$email = "client.v8.$n@example.com"
$client = Poster "$GW/service-clients/api/customers" @{ nom = "Client V8"; email = $email; plafondCredit = 1000 }
$date = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")
$tournee = Poster "$GW/service-reseau/api/routes" @{ nom = "Casa-Rabat V8"; villeDepart = "Casablanca"; villeArrivee = "Rabat"; dateDepart = $date; dureeEstimee = 2; capaciteColis = 2 }
Write-Host "  Client $($client.id) ($email), tournee $($tournee.id) (capacite 2)"

$cle1 = "v8-nominal-$n"
$corps1 = @{ customerId = $client.id; destinataireNom = "Ahmed"; adresseDestinataire = "12 rue Hassan II, Rabat"; poids = 2; routeId = $tournee.id }
$r1 = PosterColis $corps1 $cle1
Verifier "POST -> 202 Accepted"                 ($r1.Code -eq 202) "(obtenu : $($r1.Code))"
Verifier "En-tete Location present"             ($r1.Location -like "*/api/shipments/$($r1.Colis.id)")
Verifier "Statut immediat EN_ATTENTE_CLIENT"    ($r1.Colis.statut -eq "EN_ATTENTE_CLIENT") "(obtenu : $($r1.Colis.statut))"
$c1 = AttendreFinSaga $r1.Colis.id
Verifier "Colis 1 CONFIRME par la saga"         ($c1.statut -eq "CONFIRME") "(obtenu : $($c1.statut))"
Verifier "1 place reservee sur la tournee"      ((Tournee $tournee.id).colisReserves -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 3. Rejeu de la meme requete (Idempotency-Key) ===" -ForegroundColor Cyan
$r1b = PosterColis $corps1 $cle1
Verifier "Rejeu -> 200 + Idempotent-Replay"     ($r1b.Code -eq 200 -and $r1b.Replay -eq "true")
Verifier "Meme colis renvoye"                   ($r1b.Colis.id -eq $r1.Colis.id)
Start-Sleep -Seconds 3
Verifier "Toujours 1 seule place reservee"      ((Tournee $tournee.id).colisReserves -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 4. Client refuse (credit insuffisant) ===" -ForegroundColor Cyan
$pauvre = Poster "$GW/service-clients/api/customers" @{ nom = "Client sans credit"; email = "pauvre.v8.$n@example.com"; plafondCredit = 1 }
$r2 = PosterColis @{ customerId = $pauvre.id; destinataireNom = "Sara"; adresseDestinataire = "5 avenue Fal Ould Oumeir, Rabat"; poids = 1; routeId = $tournee.id } "v8-credit-$n"
$c2 = AttendreFinSaga $r2.Colis.id
Verifier "Colis ANNULE (colis.client.refuse)"   ($c2.statut -eq "ANNULE") "(obtenu : $($c2.statut))"
Verifier "Motif dans le suivi : credit"         (@($c2.jalons | Where-Object { $_.commentaire -like "*dit insuffisant*" }).Count -eq 1)
Verifier "Aucune place prise"                   ((Tournee $tournee.id).colisReserves -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 5. Place refusee (adresse hors de Rabat) ===" -ForegroundColor Cyan
$r3 = PosterColis @{ customerId = $client.id; destinataireNom = "Youssef"; adresseDestinataire = "3 rue de Fes, Marrakech"; poids = 1; routeId = $tournee.id } "v8-ville-$n"
$c3 = AttendreFinSaga $r3.Colis.id
Verifier "Colis ANNULE (colis.place.refusee)"   ($c3.statut -eq "ANNULE") "(obtenu : $($c3.statut))"
Verifier "Motif dans le suivi : ville d'arrivee" (@($c3.jalons | Where-Object { $_.commentaire -like "*Rabat*" -and $_.commentaire -like "*annul*" }).Count -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 6. Tournee pleine (capacite 2) ===" -ForegroundColor Cyan
$r4 = PosterColis @{ customerId = $client.id; destinataireNom = "Nadia"; adresseDestinataire = "8 bd Mohammed V, Rabat"; poids = 1; routeId = $tournee.id } "v8-place2-$n"
$c4 = AttendreFinSaga $r4.Colis.id
Verifier "Colis 4 CONFIRME (2e et derniere place)" ($c4.statut -eq "CONFIRME") "(obtenu : $($c4.statut))"
$r5 = PosterColis @{ customerId = $client.id; destinataireNom = "Omar"; adresseDestinataire = "1 rue Patrice Lumumba, Rabat"; poids = 1; routeId = $tournee.id } "v8-plein-$n"
$c5 = AttendreFinSaga $r5.Colis.id
Verifier "Colis 5 ANNULE (tournee pleine)"      ($c5.statut -eq "ANNULE") "(obtenu : $($c5.statut))"
Verifier "Tournee : 2/2 places"                 ((Tournee $tournee.id).colisReserves -eq 2)

# ------------------------------------------------------------
Write-Host "`n=== 7. Compensation : annulation d'un colis confirme ===" -ForegroundColor Cyan
$a = Poster "$EXP/$($r1.Colis.id)/annulation" @{ motif = "Le client renonce" }
Verifier "Colis 1 ANNULE"                       ($a.statut -eq "ANNULE")
$debut = Get-Date
do { Start-Sleep -Seconds 1; $t = Tournee $tournee.id } while ($t.colisReserves -ne 1 -and ((Get-Date) - $debut).TotalSeconds -lt 20)
Verifier "Place liberee par service-reseau (2 -> 1)" ($t.colisReserves -eq 1) "(obtenu : $($t.colisReserves))"
try { Poster "$EXP/$($r1.Colis.id)/annulation" @{ motif = "Encore" } | Out-Null; $code = 200 }
catch { $code = [int]$_.Exception.Response.StatusCode }
Verifier "2e annulation refusee (409)"          ($code -eq 409) "(obtenu : $code)"
Start-Sleep -Seconds 3
Verifier "Aucune 2e liberation (toujours 1)"    ((Tournee $tournee.id).colisReserves -eq 1)

# ------------------------------------------------------------
Write-Host "`n=== 8. Enveloppe des evenements (colis 1) ===" -ForegroundColor Cyan
function LireTopic($Topic) {
    $lignes = docker exec $KAFKA $BIN/kafka-console-consumer.sh --bootstrap-server kafka:29092 --topic $Topic --from-beginning --property print.key=true --timeout-ms 6000 2>$null
    @($lignes | ForEach-Object { $p = $_ -split "`t", 2; if ($p.Count -eq 2) { $p[1] | ConvertFrom-Json } } | Where-Object { $_.colis.numeroSuivi -eq $r1.Colis.numeroSuivi })
}
$cree = @(LireTopic "colis.cree")
$conf = @(LireTopic "colis.confirme")
Verifier "colis.cree : 1 message, causationId vide"         ($cree.Count -eq 1 -and -not $cree[0].causationId)
Verifier "colis.confirme : 1 message"                       ($conf.Count -eq 1)
Verifier "correlationId = Idempotency-Key partout"          ($cree[0].correlationId -eq $cle1 -and $conf[0].correlationId -eq $cle1)
Verifier "Enveloppe complete (eventId, eventVersion=1, occurredAt)" ($conf[0].eventId -and $conf[0].eventVersion -eq 1 -and $conf[0].occurredAt)
Verifier "Payload enrichi (email + tournee)"                ($conf[0].colis.emailClient -eq $email -and $conf[0].colis.villeArrivee -eq "Rabat")

# ------------------------------------------------------------
Write-Host "`n=== 9. Notifications (max 30 s) ===" -ForegroundColor Cyan
$debut = Get-Date
do {
    Start-Sleep -Seconds 2
    $notifs = LireListe "$GW/service-notification/api/notifications?customerId=$($client.id)"
} while ($notifs.Count -lt 5 -and ((Get-Date) - $debut).TotalSeconds -lt 30)
$notifs | Sort-Object id | ForEach-Object { Write-Host ("  {0,-16} {1,-20} {2}" -f $_.typeEvenement, $_.reference, $_.statutEnvoi) }
$types = @($notifs | ForEach-Object typeEvenement)
Verifier "2 e-mails colis.confirme (colis 1 et 4)" (@($types | Where-Object { $_ -eq "colis.confirme" }).Count -eq 2)
Verifier "3 e-mails colis.annule (ville, pleine, annulation)" (@($types | Where-Object { $_ -eq "colis.annule" }).Count -eq 3)
Verifier "Plus d'e-mail colis.cree (remplace par colis.confirme)" (-not ($types -contains "colis.cree"))

Write-Host "`n=== RESULTAT : $script:ok OK / $script:ko KO ===`n" -ForegroundColor Yellow
