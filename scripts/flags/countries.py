"""The countries in the flag quiz: UN members plus the two observer states (the Vatican and
Palestine), minus the excluded ones."""

UN_MEMBERS = """
AF AL DZ AD AO AG AR AM AU AT AZ BS BH BD BB BY BE BZ BJ BT BO BA BW BR BN BG BF BI CV KH CM CA CF TD
CL CN CO KM CG CR CI HR CU CY CZ KP CD DK DJ DM DO EC EG SV GQ ER EE SZ ET FJ FI FR GA GM GE DE GH GR
GD GT GN GW GY HT HN HU IS IN ID IR IQ IE IL IT JM JP JO KZ KE KI KW KG LA LV LB LS LR LY LI LT LU MG
MW MY MV ML MT MH MR MU MX FM MC MN ME MA MZ MM NA NR NP NL NZ NI NE NG MK NO OM PK PW PA PG PY PE PH
PL PT QA KR MD RO RU RW KN LC VC WS SM ST SA SN RS SC SL SG SK SI SB SO ZA SS ES LK SD SR SE CH SY TJ
TH TL TG TO TT TN TR TM TV UG UA AE GB TZ US UY UZ VU VE VN YE ZM ZW
""".split()

OBSERVERS = ["VA", "PS"]

# code: reason (pt-BR, one line)
EXCLUDED = {
    "AF": "bandeira em disputa: o Talibã usa uma, a ONU ainda mostra a da república",
    "IR": "oposição e protestos de 2026 querem trocar pela bandeira do Leão e Sol",
    "BY": "oposição usa outra bandeira (branca, vermelha e branca)",
    "KP": "bandeira mudou em 2026 e as medidas novas não foram publicadas oficialmente",
    "SS": "país recente (2011)",
    "ME": "país recente (2006)",
    "TL": "país recente (2002)",
}

assert len(UN_MEMBERS) == 193, len(UN_MEMBERS)
assert len(set(UN_MEMBERS)) == 193

INCLUDED = [c for c in UN_MEMBERS + OBSERVERS if c not in EXCLUDED]
