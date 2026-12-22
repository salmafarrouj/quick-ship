# ============================================================
# Quick-Ship - V8.2 : CQRS (vue de lecture colis_vue + projection) - test de bout en bout
# Prerequis : comme v8-saga.ps1 (docker compose, 7 topics, 7 applications demarrees)
# Lancer depuis la racine : .\tests\v82-cqrs.ps1
# La partie 7 (lecture autonome) vous demande d'arreter service-clients et service-reseau.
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
function Poster($Url, $Corps, $Cle) {
    $h = @{}; if ($Cle) { $h["Idempotency-Key"] = $Cle }
    if ($null -eq $Corps) { return Invoke-RestMethod -Method Post -Uri $Url -Headers $h }
    Invoke-RestMethod -Method Post -Uri $Url -ContentType "application/json" -Headers $h -Body ($Corps | ConvertTo-Json)
}
function Vue($Id) { Invoke-RestMethod "$EXP/$Id/details" }
function AttendreVue($Id, $Statut, $Secondes) {
    $debut = Get-Date
    do { Start-Sleep -Seconds 1; $v = Vue $Id } while ($v.statut -ne $Statut -and ((Get-Date) - $debut).TotalSeconds -lt $Secondes)
    return $v
}
function LireTopic($Topic, $Numero) {
    $lignes = docker exec $KAFKA $BIN/kafka-console-consumer.sh --bootstrap-server kafka:29092 --topic $Topic --from-beginning --property print.key=true --timeout-ms 6000 2>$null
    ,@($lignes | ForEach-Object {
        $p = $_ -split "`t", 2
        if ($p.Count -eq 2) { $j = $p[1] | ConvertFrom-Json; if ($j.colis.numeroSuivi -eq $Numero) { [pscustomobject]@{ Cle = $p[0]; Brut = $p[1] } } }
    })
}
function Republier($Topic, $Message) {
    "$($Message.Cle)|$($Message.Brut)" | docker exec -i $KAFKA $BIN/kafka-console-producer.sh --bootstrap-server kafka:29092 --topic $Topic --property parse.key=true --property "key.separator=|" 2>$null
}

# ------------------------------------------------------------
Write-Host "`n=== 1. La vue nait dans la transaction du POST ===" -ForegroundColor Cyan
$n = Get-Random
$client = Poster "$GW/service-clients/api/customers" @{ nom = "Client V82"; email = "client.v82.$n@example.com"; plafondCredit = 1000 }
$date = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")
$tournee = Poster "$GW/service-reseau/api/routes" @{ nom = "Casa-Rabat V82"; villeDepart = "Casablanca"; villeArrivee = "Rabat"; dateDepart = $date; dureeEstimee = 2; capaciteColis = 5 }
$c1 = Poster $EXP @{ customerId = $client.id; destinataireNom = "Ahmed"; adresseDestinataire = "12 rue Hassan II, Rabat"; poids = 2; routeId = $tournee.id } "v82-a-$n"
$v = Vue $c1.id
Write-Host "  Colis $($c1.numeroSuivi) : statut dans la vue juste apres le POST = $($v.statut)"
Verifier "GET /details repond tout de suite (vue creee avec le colis)" ($v.numeroSuivi -eq $c1.numeroSuivi)

# ------------------------------------------------------------
Write-Host "`n=== 2. La projection met la vue a jour (contrat enrichi) ===" -ForegroundColor Cyan
$v = AttendreVue $c1.id "CONFIRME" 30
Verifier "Vue CONFIRME"                           ($v.statut -eq "CONFIRME") "(obtenu : $($v.statut))"
Verifier "Nom du client dans la vue (venu du contrat)" ($v.nomClient -eq "Client V82") "(obtenu : $($v.nomClient))"
Verifier "E-mail du client dans la vue"           ($v.emailClient -eq "client.v82.$n@example.com")
Verifier "Tournee dans la vue (Casablanca -> Rabat)" ($v.villeDepart -eq "Casablanca" -and $v.villeArrivee -eq "Rabat" -and $v.dateDepart -eq $date)

# ------------------------------------------------------------
Write-Host "`n=== 3. Refus : la vue passe a ANNULE avec le motif ===" -ForegroundColor Cyan
$pauvre = Poster "$GW/service-clients/api/customers" @{ nom = "Client sans credit"; email = "pauvre.v82.$n@example.com"; plafondCredit = 1 }
$c2 = Poster $EXP @{ customerId = $pauvre.id; destinataireNom = "Sara"; adresseDestinataire = "5 avenue Fal Ould Oumeir, Rabat"; poids = 1; routeId = $tournee.id } "v82-b-$n"
$v2 = AttendreVue $c2.id "ANNULE" 30
Verifier "Vue ANNULE"                             ($v2.statut -eq "ANNULE") "(obtenu : $($v2.statut))"
Verifier "Motif dans la vue (credit insuffisant)" ($v2.motif -like "*dit insuffisant*")

# ------------------------------------------------------------
Write-Host "`n=== 4. Cycle de vie : depart puis livraison ===" -ForegroundColor Cyan
Poster "$EXP/$($c1.id)/depart" $null | Out-Null
Verifier "Vue EN_TRANSIT apres le depart"         ((AttendreVue $c1.id "EN_TRANSIT" 20).statut -eq "EN_TRANSIT")
Poster "$EXP/$($c1.id)/livraison" @{ receptionnaire = "Ahmed" } | Out-Null
Verifier "Vue LIVRE apres la livraison"           ((AttendreVue $c1.id "LIVRE" 20).statut -eq "LIVRE")

# ------------------------------------------------------------
Write-Host "`n=== 5. Garde d'ordre : un ancien fait ne fait jamais reculer la vue ===" -ForegroundColor Cyan
$ancien = LireTopic "colis.place.reservee" $c1.numeroSuivi
Verifier "Fait colis.place.reservee retrouve"     ($ancien.Count -eq 1)
Republier "colis.place.reservee" $ancien[0]
Write-Host "  colis.place.reservee (CONFIRME) republie pour un colis LIVRE, attente 8 s..."
Start-Sleep -Seconds 8
Verifier "La vue reste LIVRE (pas de retour a CONFIRME)" ((Vue $c1.id).statut -eq "LIVRE")
$groupe = docker exec $KAFKA $BIN/kafka-consumer-groups.sh --bootstrap-server kafka:29092 --describe --group service-expeditions-projection 2>$null
Verifier "La projection a son propre groupe (service-expeditions-projection)" (@($groupe | Where-Object { $_ -match "^service-expeditions-projection\s" }).Count -ge 18)

# ------------------------------------------------------------
Write-Host "`n=== 6. Reconstruction : vues remises a zero, puis relecture des topics ===" -ForegroundColor Cyan
$r = Poster "$EXP/vue/reconstruction" $null
Write-Host "  $($r.vuesReinitialisees) vue(s) remise(s) a zero, la projection relit depuis le debut..."
Verifier "Vues reinitialisees"                    ($r.vuesReinitialisees -ge 2)
$v1 = AttendreVue $c1.id "LIVRE" 90
$v2 = AttendreVue $c2.id "ANNULE" 30
Verifier "Colis 1 reconstruit : LIVRE"            ($v1.statut -eq "LIVRE") "(obtenu : $($v1.statut))"
Verifier "Colis 1 reconstruit : client et tournee" ($v1.nomClient -eq "Client V82" -and $v1.villeArrivee -eq "Rabat")
Verifier "Colis 2 reconstruit : ANNULE + motif"   ($v2.statut -eq "ANNULE" -and $v2.motif -like "*dit insuffisant*")

# ------------------------------------------------------------
Write-Host "`n=== 7. Lecture autonome (service-clients et service-reseau arretes) ===" -ForegroundColor Cyan
$rep = Read-Host "  Arretez service-clients et service-reseau (Ctrl+C dans leurs onglets), attendez 5 s, puis tapez o + Entree (n pour passer)"
if ($rep -eq "o") {
    try { $v = Vue $c1.id; $okLecture = ($v.statut -eq "LIVRE" -and $v.nomClient -eq "Client V82" -and $v.villeArrivee -eq "Rabat") } catch { $okLecture = $false }
    Verifier "GET /details complet sans service-clients ni service-reseau" $okLecture
    Write-Host "  Vous pouvez relancer service-reseau et service-clients."
} else { Write-Host "  (partie 7 passee)" }

Write-Host "`n=== RESULTAT : $script:ok OK / $script:ko KO ===`n" -ForegroundColor Yellow
