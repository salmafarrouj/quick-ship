# ============================================================
# Quick-Ship - V6 etape 2 : demonstration du Circuit Breaker
# Prerequis : avoir lance .\tests\v6-etape1.ps1 (le colis 1 doit exister)
# Lancer depuis la racine : .\tests\v6-etape2.ps1
# ============================================================

$GW  = "http://localhost:8080"
$EXP = "$GW/service-expeditions/api"
$NOM = "RouteClientfindByIdLong"
$script:ok = 0; $script:ko = 0
$script:etatsVus = @()
$script:tempsOuvert = @()

function Verifier($Nom, $Condition, $Detail = "") {
    if ($Condition) { Write-Host "OK  $Nom" -ForegroundColor Green; $script:ok++ }
    else { Write-Host "KO  $Nom $Detail" -ForegroundColor Red; $script:ko++ }
}
function LireJson($Url) {
    $r = Invoke-WebRequest -Uri $Url -UseBasicParsing
    $donnees = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    $donnees
}
function EtatCircuit {
    $c = @(LireJson "$EXP/resilience/circuits") | Where-Object nom -eq $NOM
    if ($c) { $c.etat } else { "?" }
}
# Consulte le colis 1 (appel Feign RouteClient.findById) et affiche duree + etat du circuit
function Consulter($Numero) {
    $chrono = [Diagnostics.Stopwatch]::StartNew()
    $d = LireJson "$EXP/shipments/1/details"
    $chrono.Stop()
    $etat = EtatCircuit
    $script:etatsVus += $etat
    if ($d.tournee) {
        $texte = "tournee OK : $($d.tournee.villeDepart) -> $($d.tournee.villeArrivee)"
        $couleur = "Green"
    } else {
        $texte = "$($d.avertissements[0])"
        if ($texte.Length -gt 95) { $texte = $texte.Substring(0, 95) + "..." }
        $couleur = "Yellow"
    }
    Write-Host ("  Appel {0,2} : {1,5} ms | circuit {2,-9} | {3}" -f $Numero, $chrono.ElapsedMilliseconds, $etat, $texte) -ForegroundColor $couleur
    return @{ ms = $chrono.ElapsedMilliseconds; etat = $etat }
}

# ---------- 1. Etat normal ----------
Write-Host "`n=== 1. service-reseau en marche ===" -ForegroundColor Cyan
try { Consulter 1 | Out-Null } catch { Write-Host "Le colis 1 n'existe pas : lance d'abord .\tests\v6-etape1.ps1" -ForegroundColor Red; exit }

# ---------- 2. Panne ----------
Write-Host "`n>>> Dans IntelliJ, ARRETE service-reseau (bouton carre rouge), puis appuie sur Entree" -ForegroundColor Magenta
Read-Host | Out-Null

Write-Host "=== 2. service-reseau arrete : 6 consultations ===" -ForegroundColor Cyan
for ($i = 1; $i -le 6; $i++) {
    $res = Consulter $i
    if ($res.etat -eq "OPEN") { $script:tempsOuvert += $res.ms }
    Start-Sleep -Milliseconds 500
}

Write-Host "`n=== 3. Creation d'un colis pendant que le circuit est OPEN ===" -ForegroundColor Cyan
$chrono = [Diagnostics.Stopwatch]::StartNew()
$corps = [Text.Encoding]::UTF8.GetBytes('{"customerId":1,"destinataireNom":"Test","adresseDestinataire":"Rue 1, Tanger","poids":1,"routeId":1}')
try {
    Invoke-WebRequest -Method Post -Uri "$EXP/shipments" -ContentType "application/json; charset=utf-8" -Body $corps -UseBasicParsing | Out-Null
    $codeCreation = 201; $messageCreation = ""
} catch {
    $codeCreation = [int]$_.Exception.Response.StatusCode
    $flux = New-Object IO.StreamReader($_.Exception.Response.GetResponseStream(), [Text.Encoding]::UTF8)
    $messageCreation = ($flux.ReadToEnd() | ConvertFrom-Json).message
}
$chrono.Stop()
Write-Host ("  POST /shipments : HTTP {0} en {1} ms : {2}" -f $codeCreation, $chrono.ElapsedMilliseconds, $messageCreation) -ForegroundColor Yellow

# ---------- 3. Retablissement ----------
Write-Host "`n>>> RELANCE service-reseau dans IntelliJ, attends 'Started ServiceReseauApplication', puis appuie sur Entree" -ForegroundColor Magenta
Read-Host | Out-Null

# service-reseau a redemarre avec une base vide : on recree la tournee 1 (appel direct, sans la Gateway)
$tournee = [Text.Encoding]::UTF8.GetBytes('{"nom":"Casa-Tanger","villeDepart":"Casablanca","villeArrivee":"Tanger","dateDepart":"2026-11-20","dureeEstimee":4,"capaciteColis":3}')
try { Invoke-WebRequest -Method Post -Uri "http://localhost:8081/api/routes" -ContentType "application/json; charset=utf-8" -Body $tournee -UseBasicParsing | Out-Null; Write-Host "  Tournee 1 recreee dans service-reseau" }
catch { Write-Host "  Impossible de recreer la tournee : service-reseau est-il bien demarre ?" -ForegroundColor Red }

Write-Host "`n=== 4. Retour a la normale (HALF_OPEN puis CLOSED, max 90 s) ===" -ForegroundColor Cyan
$debut = Get-Date; $n = 1
do {
    $res = Consulter $n; $n++
    if ($res.etat -ne "CLOSED") { Start-Sleep -Seconds 4 }
} while ($res.etat -ne "CLOSED" -and ((Get-Date) - $debut).TotalSeconds -lt 90)

# ---------- Bilan ----------
Write-Host "`n=== Verifications ===" -ForegroundColor Cyan
Verifier "Le circuit est passe OPEN pendant la panne"             ($script:etatsVus -contains "OPEN")
Verifier "En OPEN, reponse immediate (< 500 ms)"                  (@($script:tempsOuvert | Where-Object { $_ -lt 500 }).Count -ge 1) "(temps : $($script:tempsOuvert -join ', ') ms)"
Verifier "Creation de colis pendant la panne : 503"               ($codeCreation -eq 503) "(obtenu : $codeCreation)"
Verifier "Message 'circuit ouvert' renvoye au client"             ($messageCreation -like "*circuit ouvert*") "(message : $messageCreation)"
Verifier "Passage par HALF_OPEN au retablissement"                ($script:etatsVus -contains "HALF_OPEN")
Verifier "Circuit revenu CLOSED, tournee de nouveau affichee"     ($res.etat -eq "CLOSED")

Write-Host ("`nResultat : {0} OK, {1} KO" -f $script:ok, $script:ko) -ForegroundColor Yellow
Write-Host "Regarde aussi les logs de service-expeditions : 'Circuit breaker ... : CLOSED_TO_OPEN' etc.`n" -ForegroundColor Cyan