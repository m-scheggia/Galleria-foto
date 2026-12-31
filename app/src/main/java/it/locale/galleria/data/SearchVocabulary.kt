package it.locale.galleria.data

import java.text.Normalizer

/**
 * Vocabolario italiano per la ricerca intelligente.
 *
 * Il modello di riconoscimento (ML Kit, incluso nell'app) restituisce etichette in inglese:
 * qui ogni etichetta è associata ai termini italiani con cui l'utente la cercherebbe.
 * Il primo termine è anche il nome mostrato nella sezione "Esplora".
 */
object SearchVocabulary {

    // Dichiarata per prima: serve già durante l'inizializzazione qui sotto.
    private val DIACRITICS = Regex("\\p{Mn}+")

    private const val RAW = """
Team|squadra,team,gruppo
Bonfire|falò,fuoco
Comics|fumetti,fumetto
Himalayan|gatto himalayano,gatto,gatti,himalayano
Iceberg|iceberg
Bento|bento
Sink|lavandino,lavello
Toy|giocattoli,giocattolo,gioco,giochi
Statue|statua,statue,scultura
Cheeseburger|hamburger,cheeseburger,panino
Tractor|trattore
Sled|slitta
Aquarium|acquario,pesci,pesce
Circus|circo
Sitting|seduti,seduto,seduta
Beard|barba
Bridge|ponte,ponti
Tights|collant,calze
Bird|uccelli,uccello,volatile
Rafting|rafting
Park|parco,parchi
Factory|fabbrica
Graduation|laurea,diploma
Porcelain|porcellana
Twig|rametti,ramoscello
Petal|petali,petalo
Cushion|cuscini,cuscino
Sunglasses|occhiali da sole,occhiali
Infrastructure|infrastrutture
Ferris wheel|ruota panoramica,giostra,luna park
Pomacentridae|pesce pagliaccio,pesci,pesce
Wetsuit|muta
Shetland sheepdog|cane pastore,cane,cani
Brig|veliero,brigantino,nave
Watercolor paint|acquerello,pittura,dipinto,quadro
Competition|gara,competizione
Cliff|scogliera,rupe
Badminton|badminton
Safari|safari
Bicycle|bicicletta,bici,biciclette
Stadium|stadio
Boat|barca,barche,imbarcazione
Smile|sorrisi,sorriso,sorridere
Surfboard|tavola da surf,surf
Fast food|fast food,panino,patatine
Sunset|tramonto,tramonti,alba
Hot dog|hot dog,panino
Shorts|pantaloncini,shorts
Bus|autobus,pullman,bus
Bullfighting|corrida,toro
Sky|cielo,nuvole
Gerbil|criceto,gerbillo,roditore
Rock|rocce,roccia,sasso,sassi,pietra,pietre
Interaction|interazione
Dress|vestito,vestiti,abito
Toe|dita dei piedi,alluce,piede,piedi
Bear|orso,orsi,orsacchiotto
Eating|mangiare
Tower|torre,torri
Brick|mattoni,mattone
Junk|rifiuti,spazzatura
Person|persone,persona,gente
Windsurfing|windsurf
Swimwear|costume da bagno,costume,bikini
Roller|pattini,rullo
Camping|campeggio,tenda
Playground|parco giochi,giostrine,scivolo
Bathroom|bagno
Laugh|risate,risata,ridere
Balloon|palloncini,palloncino,mongolfiera
Concert|concerto,concerti
Prom|ballo,festa
Construction|cantiere,costruzione,lavori
Product|prodotto
Reef|barriera corallina,corallo
Picnic|picnic,scampagnata
Wreath|ghirlanda,corona
Wheelbarrow|carriola
Boxer|pugile,boxe
Necklace|collana,collane
Bracelet|braccialetto,bracciale
Casino|casinò
Windshield|parabrezza
Stairs|scale,scala,scalinata
Computer|computer,pc,portatile
Cookware and bakeware|pentole,pentola,padella,teglia
Monochrome|bianco e nero,monocromatico
Chair|sedie,sedia
Poster|poster,manifesto,locandina
Bar|bar,bancone
Shipwreck|relitto,naufragio
Pier|molo,pontile
Community|comunità
Caving|speleologia
Cave|grotta,caverna
Tie|cravatta
Cabinetry|mobili,mobile,armadio
Underwater|sott'acqua,subacqueo,fondale
Clown|pagliaccio,clown
Nightclub|discoteca,locale
Cycling|ciclismo,bici
Comet|cometa
Mortarboard|cappello di laurea,tocco,laurea
Track|pista,binari
Christmas|natale,albero di natale,natalizio,presepe
Church|chiesa,chiese
Clock|orologio,orologi,sveglia
Dude|ragazzo,tizio
Cattle|mucche,mucca,bovini,bestiame
Jungle|giungla
Desk|scrivania
Curling|curling
Cuisine|piatti,piatto,cucina
Cat|gatti,gatto,gattino,gattini,micio,felino
Juice|succo,spremuta
Couscous|cuscus,couscous
Screenshot|screenshot,schermata
Crew|equipaggio,gruppo
Skyline|skyline,panorama,città
Stuffed toy|peluche,pupazzo,orsacchiotto
Cookie|biscotti,biscotto
Tile|piastrelle,mattonelle
Hanukkah|hanukkah
Crochet|uncinetto
Skateboarder|skater,skateboard
Clipper|veliero,clipper
Nail|unghie,unghia,smalto,chiodo
Cola|cola,bibita,lattina
Cutlery|posate,forchetta,coltello,cucchiaio
Menu|menu,menù
Sari|sari
Plush|peluche,pupazzo
Pocket|tasca
Neon|neon,insegna
Icicle|ghiaccioli,ghiacciolo
Pasteles|pasteles
Chain|catena
Dance|ballo,danza,ballare
Dune|dune,duna
Santa claus|babbo natale
Thanksgiving|ringraziamento
Tuxedo|smoking
Mouth|bocca,labbra
Desert|deserto
Dinosaur|dinosauro,dinosauri
Mufti|abito civile
Fire|fuoco,fiamme,incendio
Bedroom|camera da letto,letto
Goggles|occhialini,maschera
Dragon|drago
Couch|divano
Sledding|slittino,slitta
Cap|cappellino,berretto
Whiteboard|lavagna
Hat|cappello,cappelli
Gelato|gelato,gelati
Cavalier|cavalier king,cane,cani
Beanie|berretto,cuffia
Jersey|maglia,maglietta
Scarf|sciarpa,foulard
Vacation|vacanza,vacanze,ferie,viaggio
Pitch|campo da calcio,campo
Blackboard|lavagna
Deejay|dj,deejay
Monument|monumento,monumenti
Bumper|paraurti
Longboard|longboard,skateboard
Waterfowl|uccelli acquatici,anatra,oca,cigno,uccello,uccelli
Flesh|pelle
Net|rete
Icing|glassa
Dalmatian|dalmata,cane,cani
Speedboat|motoscafo,barca
Trunk|tronco,baule
Coffee|caffè,tazzina
Soccer|calcio,pallone
Ragdoll|gatto ragdoll,gatto,gatti
Food|cibo,mangiare,piatto,pietanza
Standing|in piedi
Fiction|finzione
Fruit|frutta,frutto
Pho|zuppa,pho
Sparkler|stelline,scintille
Presentation|presentazione
Swing|altalena
Cairn terrier|terrier,cane,cani
Forest|bosco,boschi,foresta
Flag|bandiera,bandiere
Frigate|fregata,nave
Foot|piedi,piede
Jacket|giacca,giubbotto
Pillow|cuscino,guanciale
Bathing|bagno
Glacier|ghiacciaio
Gymnastics|ginnastica
Ear|orecchie,orecchio
Flora|piante,vegetazione,flora
Shell|conchiglie,conchiglia
Grandparent|nonni,nonno,nonna
Ruins|rovine,rudere
Eyelash|occhi,occhio,ciglia
Bunk bed|letto a castello
Balance|equilibrio
Backpacking|escursione,zaino,trekking
Horse|cavalli,cavallo
Glitter|brillantini,glitter
Saucer|piattino
Hair|capelli,chioma
Miniature|miniatura
Crowd|folla,gente
Curtain|tende,tenda
Icon|icona
Pixie-bob|gatto pixie-bob,gatto,gatti
Herd|mandria,gregge
Insect|insetti,insetto
Ice|ghiaccio
Bangle|bracciale
Flap|aletta
Jewellery|gioielli,gioiello
Knitting|lavoro a maglia,maglia
Centrepiece|centrotavola
Outerwear|cappotto,giubbotto
Love|amore
Muscle|muscoli,muscolo
Motorcycle|moto,motocicletta
Money|soldi,denaro,banconote
Mosque|moschea
Tableware|stoviglie,piatti
Ballroom|sala da ballo
Kayak|kayak,canoa
Leisure|tempo libero,svago
Receipt|scontrino,scontrini,ricevuta
Lake|lago,laghi
Lighthouse|faro
Bridle|briglie
Leather|pelle,cuoio
Horn|corna,corno
Strap|cinturino,cinghia
Lego|lego,mattoncini
Scuba diving|immersione,sub
Leggings|leggings
Pool|piscina
Musical instrument|strumenti musicali,strumento
Musical|musical
Metal|metallo
Moon|luna
Blazer|giacca
Marriage|matrimonio,nozze,sposi
Mobile phone|telefono,cellulare,smartphone
Militia|militari
Tablecloth|tovaglia
Party|festa,feste,party
Nebula|nebulosa
News|notizie
Newspaper|giornale,quotidiano
Piano|pianoforte,piano
Plant|piante,pianta
Passport|passaporto,documento,documenti
Penguin|pinguino,pinguini
Shikoku|shikoku,cane,cani
Palace|palazzo,palazzi
Doily|centrino
Polo|polo
Paper|documenti,documento,carta,foglio
Pop music|musica pop
Skiff|barchetta,barca
Pizza|pizza
Pet|animali domestici,animale domestico
Quilting|trapunta
Cage|gabbia
Skateboard|skateboard
Surfing|surf
Rugby|rugby
Lipstick|rossetto,trucco
River|fiume,fiumi,torrente
Race|gara,corsa
Rowing|canottaggio,remare
Road|strada,strade,via
Running|corsa,correre
Room|stanza,camera
Roof|tetto,tetti
Star|stelle,stella
Sports|sport
Shoe|scarpe,scarpa
Tubing|ciambella
Space|spazio
Sleep|dormire,sonno,nanna
Skin|pelle
Swimming|nuoto,nuotare
School|scuola
Sushi|sushi
Loveseat|divanetto,divano
Superman|superman
Cool|figo
Skiing|sci,sciare
Submarine|sottomarino
Song|canzone
Class|classe,lezione
Skyscraper|grattacieli,grattacielo
Volcano|vulcano
Television|televisione,tv
Rein|redini
Tattoo|tatuaggi,tatuaggio
Train|treno,treni
Handrail|corrimano,ringhiera
Cup|tazza,bicchiere
Vehicle|veicoli,veicolo,mezzo
Handbag|borsa,borsetta
Lampshade|lampada,paralume
Event|evento
Wine|vino
Wing|ali,ala
Wheel|ruota,ruote
Wakeboarding|wakeboard
Web page|pagina web,sito
Ranch|ranch,fattoria
Fishing|pesca,pescare
Heart|cuore,cuori
Cotton|cotone
Cappuccino|cappuccino
Bread|pane
Sand|sabbia
Museum|museo
Helicopter|elicottero
Mountain|montagna,montagne,monte,monti
Duck|anatra,anatre,papera
Soil|terra,terreno
Turtle|tartaruga
Crocodile|coccodrillo
Musician|musicista
Sneakers|sneakers,scarpe da ginnastica,scarpe
Wool|lana
Ring|anello,anelli
Singer|cantante
Carnival|carnevale
Snowboarding|snowboard
Waterskiing|sci nautico
Wall|muro,parete
Rocket|razzo
Countertop|piano di lavoro,bancone
Beach|spiaggia,mare
Rainbow|arcobaleno
Branch|rami,ramo
Moustache|baffi
Garden|giardino
Gown|abito lungo,vestito
Field|prato,campo,campi
Dog|cani,cane,cagnolino,cucciolo,cuccioli
Superhero|supereroe
Flower|fiori,fiore
Placemat|tovaglietta
Subwoofer|casse,altoparlante
Cathedral|cattedrale,duomo
Building|edifici,edificio,palazzo
Airplane|aereo,aerei,aeroplano
Fur|pelo,pelliccia
Bull|toro
Bench|panchina,panca
Temple|tempio
Butterfly|farfalle,farfalla
Model|modella,modello
Marathon|maratona
Needlework|ricamo,cucito
Kitchen|cucina
Castle|castello,castelli
Aurora|aurora boreale,aurora
Larva|bruco,larva
Racing|corsa,gara
Airliner|aereo di linea,aereo
Dam|diga
Textile|tessuto,stoffa
Groom|sposo
Fun|divertimento
Steaming|fumante,vapore
Vegetable|verdure,verdura,ortaggi
Unicycle|monociclo
Jeans|jeans
Flowerpot|vaso di fiori,vaso
Drawer|cassetto
Cake|torta,torte,dolce,dolci
Armrest|bracciolo
Aviation|aviazione
Fog|nebbia
Fireworks|fuochi d'artificio
Farm|fattoria
Seal|foca
Shelf|scaffale,mensola,libreria
Bangs|frangia,frangetta
Lightning|fulmine,fulmini,temporale
Van|furgone
Sphynx|gatto sphynx,gatto,gatti
Tire|pneumatico,gomma
Denim|denim,jeans
Prairie|prateria
Snorkeling|snorkeling,maschera
Umbrella|ombrello,ombrellone
Asphalt|asfalto
Sailboat|barca a vela,vela,barca
Basset hound|bassotto,basset,cane,cani
Pattern|motivo,fantasia
Supper|cena
Veil|velo
Waterfall|cascata,cascate
Lunch|pranzo
Odometer|contachilometri,cruscotto
Baby|bambini,bambino,bambina,neonato,bebè
Glasses|occhiali
Car|auto,automobile,macchina,macchine
Aircraft|aereo,velivolo
Hand|mani,mano,dita
Rodeo|rodeo
Canyon|canyon
Meal|pasto,pasti
Softball|softball
Alcohol|alcol,drink,cocktail
Bride|sposa
Swamp|palude
Pie|crostata,torta
Bag|borsa,zaino
Joker|joker
Supervillain|supercattivo
Army|esercito,soldati
Canoe|canoa
Selfie|selfie,autoscatto
Rickshaw|risciò
Barn|fienile,stalla
Archery|tiro con l'arco
Aerospace engineering|aerospazio
Storm|tempesta,temporale
Helmet|casco
"""

    /** Categorie generiche: una parola trova tutte le etichette del gruppo. */
    private val CATEGORIES: List<Pair<List<String>, List<String>>> = listOf(
        listOf("animali", "animale") to listOf(
            "Cat", "Dog", "Bird", "Horse", "Bear", "Cattle", "Duck", "Turtle", "Crocodile", "Penguin",
            "Butterfly", "Insect", "Seal", "Bull", "Herd", "Pet", "Waterfowl", "Gerbil", "Larva",
            "Himalayan", "Ragdoll", "Sphynx", "Pixie-bob", "Shetland sheepdog", "Cavalier", "Dalmatian",
            "Cairn terrier", "Shikoku", "Basset hound", "Pomacentridae", "Aquarium",
        ),
        listOf("persone", "persona", "gente", "volti", "volto", "faccia", "facce", "viso") to listOf(
            "Person", "Selfie", "Smile", "Laugh", "Baby", "Beard", "Moustache", "Hair", "Bangs",
            "Mouth", "Ear", "Eyelash", "Crowd", "Team", "Crew", "Bride", "Groom", "Grandparent", "Dude",
        ),
        listOf("corpo", "parti del corpo") to listOf(
            "Hand", "Foot", "Toe", "Mouth", "Ear", "Eyelash", "Hair", "Beard", "Nail", "Skin", "Muscle", "Tattoo",
        ),
        listOf("cibo", "mangiare", "cucina", "piatti") to listOf(
            "Food", "Meal", "Cuisine", "Lunch", "Supper", "Pizza", "Sushi", "Cake", "Pie", "Bread", "Fruit",
            "Vegetable", "Cookie", "Gelato", "Hot dog", "Cheeseburger", "Fast food", "Bento", "Pho",
            "Couscous", "Pasteles", "Icing", "Eating",
        ),
        listOf("bevande", "bere", "drink") to listOf("Coffee", "Cappuccino", "Juice", "Cola", "Wine", "Alcohol", "Cup"),
        listOf("natura", "paesaggio", "paesaggi", "panorama") to listOf(
            "Sky", "Sunset", "Mountain", "Lake", "River", "Beach", "Forest", "Jungle", "Waterfall", "Field",
            "Flower", "Plant", "Flora", "Cliff", "Canyon", "Desert", "Dune", "Glacier", "Rainbow", "Volcano",
            "Prairie", "Swamp", "Aurora", "Garden", "Park",
        ),
        listOf("mare", "estate") to listOf(
            "Beach", "Sand", "Swimwear", "Underwater", "Reef", "Pier", "Surfing", "Surfboard", "Swimming",
            "Shell", "Snorkeling", "Sailboat", "Boat", "Pool",
        ),
        listOf("neve", "inverno", "montagna") to listOf(
            "Skiing", "Snowboarding", "Sled", "Sledding", "Ice", "Icicle", "Glacier", "Mountain", "Beanie",
        ),
        listOf("veicoli", "veicolo", "mezzi", "trasporti") to listOf(
            "Car", "Bus", "Bicycle", "Motorcycle", "Train", "Airplane", "Airliner", "Aircraft", "Boat",
            "Sailboat", "Speedboat", "Van", "Tractor", "Helicopter", "Vehicle", "Wheel", "Tire",
        ),
        listOf("sport") to listOf(
            "Sports", "Soccer", "Rugby", "Skiing", "Surfing", "Swimming", "Cycling", "Running", "Marathon",
            "Gymnastics", "Badminton", "Softball", "Racing", "Rowing", "Stadium", "Competition", "Team",
        ),
        listOf("festa", "feste", "evento", "celebrazione") to listOf(
            "Party", "Christmas", "Carnival", "Concert", "Marriage", "Fireworks", "Balloon", "Prom",
            "Hanukkah", "Thanksgiving", "Graduation", "Cake", "Sparkler",
        ),
        listOf("vestiti", "abbigliamento", "moda") to listOf(
            "Dress", "Jacket", "Shoe", "Sneakers", "Hat", "Cap", "Jeans", "Shorts", "Scarf", "Tie", "Blazer",
            "Gown", "Outerwear", "Jersey", "Swimwear", "Sunglasses", "Glasses", "Handbag",
        ),
        listOf("documenti", "documento", "testo", "carta") to listOf(
            "Paper", "Receipt", "Passport", "Screenshot", "Newspaper", "Menu", "Web page", "Poster",
        ),
        listOf("casa", "interni") to listOf(
            "Room", "Bedroom", "Kitchen", "Bathroom", "Couch", "Chair", "Cushion", "Pillow", "Curtain",
            "Shelf", "Desk", "Cabinetry", "Countertop", "Lampshade",
        ),
        listOf("città", "edifici", "architettura") to listOf(
            "Building", "Skyscraper", "Skyline", "Road", "Bridge", "Tower", "Church", "Cathedral", "Castle",
            "Monument", "Palace", "Temple", "Mosque", "Museum", "Ruins",
        ),
    )

    /** Etichette troppo astratte per comparire tra i suggerimenti di "Esplora". */
    private val NOT_EXPLORABLE = setOf(
        "Fun", "Cool", "Event", "Leisure", "Interaction", "Product", "Pattern", "Monochrome", "Love",
        "Dude", "Flesh", "Junk", "Fiction", "Icon", "Model", "Sitting", "Standing", "Metal", "Textile",
        "Infrastructure", "Community", "Balance", "Flap", "Strap", "Room", "Wall", "Asphalt", "Skin",
        "Musical", "Militia", "Mufti", "Steaming", "Tubing", "Vacation", "Space", "Soil", "Wheel", "Tire",
    )

    private class Term(val normalized: String)

    /** Termini (normalizzati) per ogni etichetta inglese. */
    private val terms: Map<String, List<Term>>
    private val displayNames: Map<String, String>
    private val categories: List<Pair<List<Term>, Set<String>>>

    init {
        val t = HashMap<String, List<Term>>()
        val d = HashMap<String, String>()
        RAW.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            val label = line.substringBefore('|')
            val words = line.substringAfter('|').split(',').map { it.trim() }.filter { it.isNotEmpty() }
            t[label] = (words + label).map { Term(normalize(it)) }
            d[label] = words.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: label
        }
        terms = t
        displayNames = d
        categories = CATEGORIES.map { (keys, labels) -> keys.map { Term(normalize(it)) } to labels.toSet() }
    }

    /** Nomi delle categorie generiche, pronti da mostrare come ricerche suggerite. */
    val categoryNames: List<String> = CATEGORIES.map { (keys, _) -> keys.first().replaceFirstChar { it.uppercase() } }

    fun displayName(label: String): String = displayNames[label] ?: label

    fun isExplorable(label: String): Boolean = label !in NOT_EXPLORABLE

    /** Minuscolo e senza accenti: "Caffè" e "caffe" sono la stessa parola. */
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .replace('’', '\'')

    /**
     * Una parola digitata corrisponde a un termine se:
     * - è uguale, oppure è l'inizio del termine (da 3 lettere: la ricerca risponde mentre si scrive);
     * - differisce solo per l'ultima lettera (singolare/plurale: gatto/gatti, mano/mani, piede/piedi).
     */
    private fun matches(word: String, term: String): Boolean {
        if (word == term) return true
        if (word.length >= 3 && term.startsWith(word)) return true
        return word.length >= 4 && word.length == term.length && word.regionMatches(0, term, 0, word.length - 1)
    }

    /** Etichette del modello che corrispondono a una singola parola (già normalizzata). */
    fun labelsFor(word: String): Set<String> {
        if (word.isEmpty()) return emptySet()
        val out = HashSet<String>()
        for ((label, list) in terms) {
            if (list.any { matches(word, it.normalized) }) out += label
        }
        // Categorie generiche ("animali", "persone", "cibo"...).
        for ((keys, labels) in categories) {
            if (keys.any { matches(word, it.normalized) }) out += labels
        }
        return out
    }

    /** Corrispondenza diretta col nome inglese per etichette non presenti nel vocabolario. */
    fun matchesUnknownLabel(word: String, label: String): Boolean =
        label !in terms && matches(word, normalize(label))
}
