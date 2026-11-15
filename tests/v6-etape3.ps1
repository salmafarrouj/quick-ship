# ============================================================
# Quick-Ship - V6 etape 3 : idempotence de la creation de colis
# Prerequis : le client 1 (Atlas Textile) existe (scenario V4 deja joue)
# Lancer depuis la racine : .\tests\v6-etape3.ps1
# ============================================================

$GW  = "http://localhost:8080"
$EXP = "$GW/service-expeditions/api"
$RES = "$GW/service-reseau/api"
$script:ok = 0; $script:ko = 0

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
function LireJson($Url) {
    $r = Invoke-WebRequest -Uri $Url -UseBasicParsing
    $donnees = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    $donnees
}
# POST avec (ou sans) cle d'idempotence : renvoie le code, le JSON et l'en-tete Idempotent-Replay
function Poster($Url, $Body, $Cle = $null) {
    $p = @{ Method = "Post"; Uri = $Url; UseBasicParsing = $true
            ContentType = "application/json; charset=utf-8"; Body = [Text.Encoding]::UTF8.GetBytes($Body) }
    if ($Cle) { $p.Headers = @{ "Idempotency-Key" = $Cle } }
    try {
        $r = Invoke-WebRequest @p
        $json = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
        return @{ code = [int]$r.StatusCode; json = $json; rejoue = $r.Headers["Idempotent-Replay"] }
    } catch {
        $code = [int]$_.Exception.Response.StatusCode
        $flux = New-Object IO.StreamReader($_.Exception.Response.GetResponseStream(), [Text.Encoding]::UTF8)
        return @{ code = $code; json = ($flux.ReadToEnd() | ConvertFrom-Json); rejoue = $null }
    }
}

Write-Host "`n=== Preparation : une tournee neuve de 5 places ===" -ForegroundColor Cyan
$t = Poster "$RES/routes" '{"nom":"Casa-Tanger V6","villeDepart":"Casablanca","villeArrivee":"Tanger","dateDepart":"2026-12-20","dureeEstimee":4,"capaciteColis":5}'
$routeId = $t.json.id
Write-Host "  Tournee $routeId creee (HTTP $($t.code))"
$avant = @(LireJson "$EXP/shipments?customerId=1").Count

$colis  = '{"customerId":1,"destinataireNom":"Samira","adresseDestinataire":"Avenue Mohammed V, Tanger","poids":2,"routeId":' + $routeId + '}'
$autre  = '{"customerId":1,"destinataireNom":"Samira","adresseDestinataire":"Avenue Mohammed V, Tanger","poids":7,"routeId":' + $routeId + '}'
$cle = [guid]::NewGuid().ToString()
Write-Host "  Cle d'idempotence : $cle"

Write-Host "`n=== Envois ===" -ForegroundColor Cyan
$r1 = Poster "$EXP/shipments" $colis $cle
Write-Host ("  1er envoi        : HTTP {0}  colis {1}" -f $r1.code, $r1.json.numeroSuivi)
$r2 = Poster "$EXP/shipments" $colis $cle
Write-Host ("  2e envoi (rejeu) : HTTP {0}  colis {1}  Idempotent-Replay={2}" -f $r2.code, $r2.json.numeroSuivi, $r2.rejoue)
$r3 = Poster "$EXP/shipments" $colis $cle
Write-Host ("  3e envoi (rejeu) : HTTP {0}  colis {1}" -f $r3.code, $r3.json.numeroSuivi)
$r4 = Poster "$EXP/shipments" $autre $cle
Write-Host ("  Meme cle, autre poids : HTTP {0}  {1}" -f $r4.code, $r4.json.message)
$r5 = Poster "$EXP/shipments" $colis
Write-Host ("  Sans cle         : HTTP {0}  colis {1}" -f $r5.code, $r5.json.numeroSuivi)

$tournee = LireJson "$RES/routes/$routeId"
$apres = @(LireJson "$EXP/shipments?customerId=1").Count

Write-Host "`n=== Verifications ===" -ForegroundColor Cyan
Verifier "1er envoi : 201 Created"                          ($r1.code -eq 201) "(obtenu : $($r1.code))"
Verifier "2e envoi avec la meme cle : 200 OK"               ($r2.code -eq 200) "(obtenu : $($r2.code))"
Verifier "Meme colis renvoye (meme numero de suivi)"        ($r2.json.numeroSuivi -eq $r1.json.numeroSuivi -and $r3.json.numeroSuivi -eq $r1.json.numeroSuivi)
Verifier "En-tete Idempotent-Replay: true"                  ($r2.rejoue -eq "true")
Verifier "Meme cle pour une autre demande : 409"            ($r4.code -eq 409) "(obtenu : $($r4.code))"
Verifier "Sans cle : comportement inchange (201)"           ($r5.code -eq 201 -and $r5.json.numeroSuivi -ne $r1.json.numeroSuivi)
Verifier "3 envois avec la cle = 1 seule place reservee (+1 sans cle = 2)" ($tournee.colisReserves -eq 2) "(obtenu : $($tournee.colisReserves))"
Verifier "Seulement 2 nouveaux colis en base"               (($apres - $avant) -eq 2) "(obtenu : $($apres - $avant))"

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow