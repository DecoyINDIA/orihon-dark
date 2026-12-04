"""Builds the 366-fold Orihon almanac catalogue (CSV + JSON).
Rules: exactly 366 unique subjects; 4 families; fixed anchors; seasonal flowers (Northern almanac);
no more than 2 of the same family in a row; Southern almanac = Northern shifted by 183 days."""
import json, csv, random, datetime

BIRDS = """Red-crowned Crane|East Asia;Indian Peafowl|South Asia;Common Kingfisher|Eurasia;Barn Owl|Global;Snowy Owl|Arctic;Atlantic Puffin|North Atlantic;Greater Flamingo|Africa & Asia;Mute Swan|Europe;Ruby-throated Hummingbird|North America;Keel-billed Toucan|Central America;Eurasian Hoopoe|Eurasia & Africa;Scarlet Macaw|South America;Emperor Penguin|Antarctica;Bald Eagle|North America;Peregrine Falcon|Global;Common Kestrel|Eurasia;European Robin|Europe;Northern Cardinal|North America;Blue Jay|North America;Eurasian Magpie|Eurasia;Common Raven|Northern Hemisphere;Warbling White-eye|East Asia;Java Sparrow|Indonesia;Mandarin Duck|East Asia;Wood Duck|North America;Grey Heron|Eurasia & Africa;Great Egret|Global;White Stork|Europe & Africa;Scarlet Ibis|South America;Roseate Spoonbill|Americas;Dalmatian Pelican|Eurasia;Wandering Albatross|Southern Ocean;Magnificent Frigatebird|Tropical Atlantic & Pacific;Northern Gannet|North Atlantic;Great Cormorant|Global;North Island Brown Kiwi|New Zealand;Kakapo|New Zealand;Kea|New Zealand;Emu|Australia;Common Ostrich|Africa;Southern Cassowary|Australia & New Guinea;Secretarybird|Africa;Shoebill|East Africa;Great Hornbill|South & Southeast Asia;European Bee-eater|Europe & Africa;Indian Roller|South Asia;Purple Sunbird|South Asia;Superb Lyrebird|Australia;Wilson's Bird-of-paradise|Indonesia;Resplendent Quetzal|Central America;Sulphur-crested Cockatoo|Australia;Budgerigar|Australia;Rosy-faced Lovebird|Southern Africa;Rainbow Lorikeet|Australia;Laughing Kookaburra|Australia;Great Spotted Woodpecker|Eurasia;European Nightjar|Eurasia & Africa;Common Swift|Eurasia & Africa;Barn Swallow|Global;Eurasian Skylark|Eurasia;Common Nightingale|Europe & Asia;Eurasian Wren|Eurasia;European Goldfinch|Europe;Eurasian Bullfinch|Eurasia;Bohemian Waxwing|Northern Hemisphere;Golden Pheasant|China;Andean Condor|South America;Harpy Eagle|South America;Osprey|Global;Red Kite|Europe;Arctic Tern|Pole to pole;Pied Avocet|Eurasia;Eurasian Oystercatcher|Eurasia;Grey Crowned Crane|East Africa;Sarus Crane|South Asia;Pheasant-tailed Jacana|South Asia;Painted Stork|South Asia;Indian Pitta|South Asia;Himalayan Monal|Himalaya;Common Myna|South Asia;Common Tailorbird|South Asia;Indian Paradise Flycatcher|South Asia;Baya Weaver|South Asia;Red-billed Blue Magpie|Himalaya & East Asia;Hoatzin|Amazon;Greater Roadrunner|North America;Snow Goose|North America;Common Loon|North America;Great Crested Grebe|Eurasia;Satin Bowerbird|Australia;Red Crossbill|Northern Hemisphere;Eurasian Nuthatch|Eurasia;Black-capped Chickadee|North America;Common Starling|Eurasia;Nicobar Pigeon|Andaman & Southeast Asia;Japanese Quail|East Asia;Common Cuckoo|Eurasia;Baltimore Oriole|North America;Scarlet Tanager|North America;Gouldian Finch|Australia;Lilac-breasted Roller|East Africa;Hyacinth Macaw|South America;Steller's Sea Eagle|Northeast Asia"""

ANIMALS = """Red Fox|Northern Hemisphere;Arctic Fox|Arctic;Fennec Fox|Sahara;Grey Wolf|Northern Hemisphere;Bengal Tiger|South Asia;Snow Leopard|Central Asia;Lion|Africa;Cheetah|Africa;Jaguar|Americas;Eurasian Lynx|Eurasia;Red Panda|Himalaya;Giant Panda|China;Brown Bear|Northern Hemisphere;Polar Bear|Arctic;Sun Bear|Southeast Asia;Koala|Australia;Red Kangaroo|Australia;Common Wombat|Australia;Platypus|Australia;Short-beaked Echidna|Australia;Sugar Glider|Australia;Asian Elephant|South Asia;African Elephant|Africa;Giraffe|Africa;Plains Zebra|Africa;Indian Rhinoceros|South Asia;Hippopotamus|Africa;Okapi|Central Africa;Bactrian Camel|Central Asia;Llama|Andes;Alpaca|Andes;American Bison|North America;Moose|Northern Hemisphere;Reindeer|Arctic;Red Deer|Europe;Chital|South Asia;Blackbuck|South Asia;Alpine Ibex|Alps;Mountain Goat|North America;Bighorn Sheep|North America;European Rabbit|Europe;Mountain Hare|Eurasia;Red Squirrel|Eurasia;Eastern Chipmunk|North America;European Hedgehog|Europe;Sea Otter|North Pacific;Eurasian Otter|Eurasia;North American Beaver|North America;European Badger|Europe;Raccoon|North America;Meerkat|Southern Africa;Indian Grey Mongoose|South Asia;Nine-banded Armadillo|Americas;Three-toed Sloth|South America;Giant Anteater|South America;Indian Pangolin|South Asia;Malayan Tapir|Southeast Asia;Capybara|South America;Ring-tailed Lemur|Madagascar;Bornean Orangutan|Borneo;Mountain Gorilla|Central Africa;Japanese Macaque|Japan;Lar Gibbon|Southeast Asia;Indian Flying Fox|South Asia;Arabian Horse|Global;Shiba Inu|Japan;Domestic Cat|Global;Blue Whale|Global oceans;Humpback Whale|Global oceans;Orca|Global oceans;Narwhal|Arctic;Beluga|Arctic;Bottlenose Dolphin|Global oceans;West Indian Manatee|Caribbean;Walrus|Arctic;Harbour Seal|Northern Hemisphere;California Sea Lion|North Pacific;Common Seahorse|Indo-Pacific;Giant Manta Ray|Global oceans;Whale Shark|Tropical oceans;Great Hammerhead|Tropical oceans;Koi|Japan;Goldfish|China;Ocellaris Clownfish|Indo-Pacific;Guineafowl Puffer|Indo-Pacific;Siamese Fighting Fish|Thailand;Freshwater Angelfish|Amazon;Common Octopus|Global oceans;Chambered Nautilus|Indo-Pacific;Moon Jellyfish|Global oceans;Green Sea Turtle|Tropical oceans;Common Starfish|North Atlantic;Caribbean Hermit Crab|Caribbean;Panther Chameleon|Madagascar;Leopard Gecko|South Asia;Green Iguana|Americas;Galapagos Tortoise|Galapagos;King Cobra|South & Southeast Asia;Gharial|South Asia;Komodo Dragon|Indonesia;Red-eyed Tree Frog|Central America;Axolotl|Mexico;Fire Salamander|Europe;Dugong|Indo-Pacific;Snowshoe Hare|North America;Musk Ox|Arctic;Wild Boar|Eurasia;Fallow Deer|Europe;Clouded Leopard|Southeast Asia;Lowland Tapir|South America"""

INSECTS = """Monarch Butterfly|Americas;Blue Morpho|South America;Common Swallowtail|Eurasia;Atlas Moth|South & Southeast Asia;Luna Moth|North America;Painted Lady|Global;Peacock Butterfly|Eurasia;Queen Alexandra's Birdwing|Papua New Guinea;Common Mormon|South Asia;Glasswing Butterfly|Central America;Brimstone|Eurasia;Emperor Moth|Europe;Elephant Hawk-moth|Eurasia;Western Honey Bee|Global;Buff-tailed Bumblebee|Europe;Violet Carpenter Bee|Europe & Asia;Emperor Dragonfly|Europe & Africa;Azure Damselfly|Europe;Seven-spot Ladybird|Eurasia;Stag Beetle|Europe;Japanese Rhinoceros Beetle|East Asia;Golden Jewel Beetle|East Asia;Sacred Scarab|Mediterranean;Common Eastern Firefly|North America;European Mantis|Global;Orchid Mantis|Southeast Asia;Desert Locust|Africa & Asia;European Field Cricket|Europe;Great Green Bush-cricket|Europe;Periodical Cicada|North America;Giant Prickly Stick Insect|Australia;Giant Leaf Insect|Southeast Asia;Leafcutter Ant|Americas;Weaver Ant|South Asia & Australia;European Paper Wasp|Europe;European Hornet|Europe;Green Drake Mayfly|Europe;Common Green Lacewing|Europe;Common Pond Skater|Europe;Green Shield Bug|Europe;Hercules Beetle|Central & South America;Goliath Beetle|Africa;Apollo Butterfly|European mountains;Red Admiral|Northern Hemisphere;Zebra Longwing|Americas;Owl Butterfly|South America;Madagascan Sunset Moth|Madagascar;Rosy Maple Moth|North America;Comet Moth|Madagascar;Hummingbird Hawk-moth|Eurasia;Common Green Darner|North America;Scarlet Darter|Europe & Asia;Banded Demoiselle|Europe;Green Orchid Bee|Americas;Ruby-tailed Wasp|Eurasia;Candela Lanternfly|Southeast Asia;Thorn Treehopper|Americas;Green Tiger Beetle|Eurasia;Blue Tiger Butterfly|South Asia;Crimson Rose|South Asia;Golden Birdwing|South Asia;Indian Moon Moth|South Asia;Domestic Silk Moth|China;Rainbow Scarab|North America;Malabar Banded Peacock|South Asia;Wasp Beetle|Europe"""

FLOWERS = """Sacred Lotus|7|South & East Asia;Cherry Blossom|4|Japan;Madonna Lily|6|Eastern Mediterranean;Greig's Tulip|4|Central Asia;Damask Rose|6|Western Asia;Tree Peony|5|China;Chrysanthemum|10|China;Camellia|2|East Asia;Bearded Iris|5|Europe;Moth Orchid|2|Southeast Asia;Lady's Slipper Orchid|5|Europe & Asia;Sunflower|8|North America;English Lavender|7|Mediterranean;Corn Poppy|6|Europe & Asia;Daffodil|3|Iberia;Spring Crocus|3|Europe;Snowdrop|2|Europe;Hyacinth|4|Eastern Mediterranean;Yulan Magnolia|4|China;Plum Blossom|2|China;Chinese Hibiscus|8|Tropical Asia;Frangipani|7|Central America;Arabian Jasmine|7|South Asia;African Marigold|10|Mexico;European White Water Lily|7|Europe;Bigleaf Hydrangea|7|East Asia;Garden Dahlia|9|Mexico;Common Zinnia|8|Mexico;Garden Cosmos|9|Mexico;Japanese Anemone|9|China;Ranunculus|4|Mediterranean;Carnation|6|Mediterranean;Barberton Daisy|6|Southern Africa;Fragrant Freesia|3|South Africa;Gardenia|6|East Asia;Common Lilac|5|Southeast Europe;Japanese Wisteria|5|Japan;Morning Glory|8|Americas;Bird of Paradise|1|South Africa;King Protea|2|South Africa;Waratah|3|Australia;Coast Banksia|10|Australia;Edelweiss|7|Alps;Trumpet Gentian|6|Alps;Forget-me-not|5|Europe;Bluebell|4|Western Europe;Foxglove|6|Europe;Lupin|6|North America;Siberian Larkspur|7|Siberia & East Asia;European Columbine|5|Europe;Blue Passionflower|8|South America;Bleeding Heart|5|East Asia;Alpine Clematis|6|European mountains;Calla Lily|4|Southern Africa;Amaryllis|12|South America;Poinsettia|12|Mexico;Kangaroo Paw|4|Australia;Cyclamen|1|Mediterranean;Primrose|3|Europe;Sweet Violet|3|Europe;Pansy|4|Europe;Oxeye Daisy|6|Europe;Cornflower|7|Europe;Scotch Thistle|7|Europe;Sweet Pea|6|Mediterranean;Garden Nasturtium|8|Andes;Hardy Fuchsia|8|South America;Great Bougainvillea|4|South America;Tiger Lily|7|East Asia;Gloriosa Lily|8|Africa & South Asia;Jacaranda|5|South America;Flame of the Forest|3|South Asia;Queen of the Night|7|Central America;Saguaro Blossom|5|Sonoran Desert;Himalayan Blue Poppy|6|Himalaya;Saffron Crocus|10|Southwest Asia;Sweet Osmanthus|9|China;Royal Azalea|4|East Asia;Tree Rhododendron|4|Himalaya;Flowering Dogwood|4|North America;Apple Blossom|5|Central Asia;Almond Blossom|2|Southwest Asia;Orange Blossom|3|Southeast Asia;Chamomile|6|Europe;Flamingo Flower|1|Colombia & Ecuador;Lobster-claw Heliconia|11|Central & South America;Torch Ginger|12|Southeast Asia;Rafflesia|11|Southeast Asia;Lenten Rose|2|Caucasus & Turkey;Winter Jasmine|1|China;Witch Hazel|1|East Asia & North America;Red Spider Lily|9|East Asia"""

def parse(s, fam):
    out=[]
    for item in s.split(";"):
        p=[x.strip() for x in item.split("|")]
        if fam=="Flower": out.append({"name":p[0],"family":fam,"month":int(p[1]),"meta":p[2]})
        else: out.append({"name":p[0],"family":fam,"meta":p[1]})
    return out

birds=parse(BIRDS,"Bird"); animals=parse(ANIMALS,"Animal"); insects=parse(INSECTS,"Insect"); flowers=parse(FLOWERS,"Flower")
TARGET={"Bird":100,"Animal":110,"Insect":66,"Flower":90}
pools={"Bird":birds,"Animal":animals,"Insect":insects,"Flower":flowers}
for k,v in pools.items():
    names=[x["name"] for x in v]
    assert len(names)==len(set(names)), (k,[n for n in names if names.count(n)>1])
    assert len(v)>=TARGET[k], (k,len(v),TARGET[k])
    pools[k]=v[:TARGET[k]]
allnames=[x["name"] for v in pools.values() for x in v]
assert len(set(allnames))==366, len(set(allnames))

# ---------- Scheduling (v1.2) ----------
# Index = day-of-year in a LEAP-year calendar (0..365). 29 Feb = 59, 1 Mar = 60 in every year.
# Anchors are pinned to the same DATE in both hemispheres.
ANCHORS={0:"Red-crowned Crane", 59:"Red-eyed Tree Frog", 365:"Arctic Tern"}
NOTES={0:"First fold of the year.",59:"The Leap Fold. Appears only on 29 February.",365:"Last fold of the year."}
dates=[datetime.date(2028,1,1)+datetime.timedelta(days=i) for i in range(366)]
rng=random.Random(20270101)
byname={x["name"]:x for v in pools.values() for x in v}
rem={k:[x for x in v if x["name"] not in ANCHORS.values()] for k,v in pools.items()}
for v in rem.values(): rng.shuffle(v)
north=[None]*366
for i,n in ANCHORS.items(): north[i]=byname[n]
# flowers: in their Northern peak month, spread across the month
for m in range(1,13):
    fl=[f for f in rem["Flower"] if f["month"]==m]
    days=[i for i in range(366) if dates[i].month==m and north[i] is None]
    step=len(days)/max(1,len(fl))
    for j,f in enumerate(fl):
        k=int(j*step+step/2)
        while north[days[k]] is not None: k=(k+1)%len(days)
        north[days[k]]=f
fams=["Bird","Animal","Insect"]
for i in range(366):
    if north[i] is not None: continue
    prev=[north[j]["family"] for j in (i-1,i-2) if j>=0 and north[j]]
    ch=[f for f in fams if rem[f] and not (len(prev)==2 and prev[0]==prev[1]==f)] or [f for f in fams if rem[f]]
    f=rng.choices(ch,[len(rem[f]) for f in ch])[0]; north[i]=rem[f].pop()
assert len({o["name"] for o in north})==366
# Southern almanac: non-anchor sequence rotated by half a year, anchors pinned.
free=[i for i in range(366) if i not in ANCHORS]; seq=[north[i] for i in free]
shift=len(seq)//2; rot=seq[shift:]+seq[:shift]
south=[None]*366
for i,n in ANCHORS.items(): south[i]=byname[n]
for i,o in zip(free,rot): south[i]=o
south_date={o["name"]:dates[i] for i,o in enumerate(south)}

# ---------- Art direction defaults ----------
MARINE="Hammerhead|Whale|Orca|Narwhal|Beluga|Dolphin|Manatee|Dugong|Seahorse|Manta|Shark|Koi|Goldfish|Clownfish|Puffer|Fighting Fish|Angelfish|Octopus|Nautilus|Jellyfish|Sea Turtle".split("|")
FLIGHTLESS="Penguin|Kiwi|Kakapo|Emu|Ostrich|Cassowary".split("|")
def pose(o,r):
    n=o["name"];fam=o["family"]
    if fam=="Flower":
        if n in("Rafflesia","Saguaro Blossom"): return "single bloom"
        return r.choice(["single bloom","bloom and bud","open, top view","stem with leaf"])
    if fam=="Insect":
        if any(k in n for k in("Leaf Insect","Stick Insect","Mantis","Treehopper","Skater","Cricket","Bush-cricket","Locust")): return r.choice(["at rest","on a stem"])
        if n.endswith(" Ant"): return r.choice(["carrying a leaf","at rest"])
        if any(k in n for k in("Beetle","Scarab","Ladybird","Bug","Lanternfly")): return r.choice(["at rest","on a stem","wings open"])
        return r.choice(["wings open","at rest","in flight","on a stem"])
    if fam=="Bird":
        if any(k in n for k in FLIGHTLESS): return r.choice(["standing","mid-stride","head turned"])
        return r.choice(["at rest","wings raised","in flight","preening","calling"])
    if any(k in n for k in MARINE): return r.choice(["swimming","turning","gliding"])
    if "Starfish" in n: return "at rest, arms spread"
    if "Crab" in n: return "sidestep"
    if any(k in n for k in("Walrus","Seal","Sea Lion")): return r.choice(["hauled out","swimming"])
    if any(k in n for k in("Cobra",)): return "hood raised"
    if any(k in n for k in("Frog","Gecko","Chameleon","Iguana","Salamander","Axolotl","Gharial","Komodo","Tortoise")): return r.choice(["at rest","on a branch" if n.endswith(("Frog","Chameleon","Iguana")) else "mid-stride"])
    if any(k in n for k in("Flying Fox","Sugar Glider")): return r.choice(["hanging","gliding"])
    if "Sea Otter" in n: return "floating on its back"
    if any(k in n for k in("Elephant","Giraffe","Rhinoceros","Hippopotamus","Bison","Moose","Camel","Okapi","Zebra","Horse","Reindeer","Deer","Llama","Alpaca","Musk Ox","Boar","Tapir","Chital","Blackbuck","Ibex","Goat","Sheep")): return r.choice(["standing","mid-stride","head turned"])
    return r.choice(["seated","mid-stride","head turned","curled","standing"])

# Paper tokens: kozo washi kuro ai jade kraft gold sakura beni  (shu stays UI-only)
PAPER_RULES=[("beni",["Scarlet","Crimson","Cardinal","Red Fox","Red Panda","Red Kite","Red Admiral","Ladybird","Poppy","Garden Rose","Hibiscus","Poinsettia","Camellia","Fire Salamander","Waratah","Flame of the Forest","Gloriosa","Red Spider","Rafflesia","Anthurium","Torch Ginger","Amaryllis","Firebug","Ruby"]),
 ("sakura",["Flamingo","Spoonbill","Axolotl","Cherry","Plum","Peony","Lotus","Azalea","Rhododendron","Apple Blossom","Almond","Moth Orchid","Lady's Slipper","Carnation","Sweet Pea","Bleeding Heart","Cosmos","Lovebird","Rosy","Dahlia","Japanese Anemone","Fuchsia","Bougainvillea","Ranunculus"]),
 ("ai",["Morpho","Kingfisher","Blue","Jay","Bluebell","Forget","Cornflower","Iris","Delphinium","Gentian","Hyacinth","Jacaranda","Wisteria","Lilac","Lavender","Hydrangea","Morning Glory","Whale","Dolphin","Manta","Hammerhead","Orca","Lupin","Columbine","Violet","Pansy","Passionflower","Clematis","Indian Roller","Lilac-breasted","Hyacinth Macaw","Azure","Common Mormon","Emperor Dragonfly"]),
 ("jade",["Tree Frog","Leaf Insect","Lacewing","Mantis","Iguana","Chameleon","Turtle","Kakapo","Kea","Luna Moth","Quetzal","Lorikeet","Budgerigar","Bush-cricket","Locust","Stick Insect","Green","Gecko","Kangaroo Paw","Heliconia","Peafowl","Jewel","Orchid Bee","Comet Moth","Indian Moon","Malabar","Mandarin Duck","Wood Duck","Gouldian","Bird-of-paradise"]),
 ("gold",["Gold","Sunflower","Daffodil","Honey Bee","Bumblebee","Lion","Giraffe","Cheetah","Jaguar","Brimstone","Marigold","Oriole","Saffron","Tulip","Zinnia","Chamomile","Oxeye","Winter Jasmine","Witch Hazel","Sweet Osmanthus","Nasturtium","Tiger Lily","Monarch","Painted Lady","Bengal Tiger","Hercules","Goliath","Weaver","Hornet","Wasp","Firefly","Sunbird","Toucan","Hoopoe","Bee-eater","Banksia","Leopard","Tanager","Swallowtail","Birdwing","Apollo","Sunset Moth","Atlas Moth","Orange Blossom","Silk Moth","Scarab"]),
 ("kozo",["Swan","Egret","Snowy Owl","Arctic Fox","Polar Bear","Snow Goose","Beluga","Stork","Crane","Arctic Tern","Lily","Magnolia","Jasmine","Gardenia","Edelweiss","Snowdrop","Frangipani","Queen of the Night","Saguaro","Cockatoo","Mountain Hare","Snowshoe","Dove","Gannet","Albatross","Lenten Rose","Cyclamen","Water Lily","Dogwood","Freesia","Mute","Thistle","King Protea","Bird of Paradise","Glasswing","Moon Jellyfish","Nautilus","Pelican","Shiba","Domestic Cat","Arabian Horse","Sea Lion","Harbour Seal","Ibex","Mountain Goat","Musk Ox","Gerbera","Chrysanthemum","Sacred Ibis"]),
 ("kuro",["Raven","Gorilla","Stag Beetle","Rhinoceros Beetle","Magpie","Cormorant","Giant Panda","Sun Bear","Frigatebird","Tapir","Condor","Common Loon","Starling","Blackbuck","Cobra","Fighting Fish","Owl Butterfly","Hornbill","Nightjar","Swift","Crossbill","Chickadee","Wild Boar","Musk"]),
 ("washi",["Wolf","Elephant","Koala","Heron","Rhinoceros","Hippopotamus","Dugong","Manatee","Gibbon","Macaque","Kangaroo","Wombat","Echidna","Platypus","Armadillo","Pangolin","Shoebill","Grey","Hedgehog","Badger","Raccoon","Lynx","Snow Leopard","Pigeon","Seahorse","Gharial","Komodo","Tortoise","Octopus","Narwhal","Walrus","Shark","Sea Eagle","Osprey","Bald Eagle","Harpy","Falcon","Kestrel","Nuthatch","Penguin","Kiwi","Emu","Ostrich","Cassowary","Mayfly","Cicada","Skater","Treehopper","Lanternfly","Barn Owl","Secretarybird","Avocet","Oystercatcher","Puffin","Kookaburra","Woodpecker","Sandpiper","Jacana","Painted Stork","Grebe","Bowerbird","Roadrunner","Starfish","Hermit Crab","Clownfish","Koi","Goldfish","Puffer","Angelfish"])]
DEFAULT={"Bird":"washi","Animal":"kraft","Insect":"kraft","Flower":"kozo"}
ACCENT={"Red-crowned Crane":"beni","Red-eyed Tree Frog":"beni","Indian Peafowl":"ai","Ocellaris Clownfish":"kozo","Koi":"beni","Giant Panda":"kozo","Orca":"kozo","Barn Swallow":"beni","European Robin":"beni","Atlantic Puffin":"beni","Mandarin Duck":"beni","Scarlet Macaw":"ai","Keel-billed Toucan":"kuro","Common Kingfisher":"beni","Monarch Butterfly":"kuro","Bengal Tiger":"kuro","Giraffe":"kraft","Plains Zebra":"kuro","Ring-tailed Lemur":"kuro","Red Panda":"kuro","Bald Eagle":"kozo","Sacred Lotus":"jade","European White Water Lily":"jade","Sunflower":"kraft"}
OVERRIDE={"Damask Rose":"sakura","Lobster-claw Heliconia":"beni","Greig's Tulip":"beni","Barberton Daisy":"gold","Flamingo Flower":"beni","Siberian Larkspur":"ai","Alpine Clematis":"ai","Himalayan Blue Poppy":"ai","California Sea Lion":"kraft","Snow Leopard":"washi","Koi":"kozo","Ocellaris Clownfish":"gold","Guineafowl Puffer":"kuro","Atlantic Puffin":"kuro","Bald Eagle":"kraft","European Robin":"kraft","Barn Swallow":"ai","Hoatzin":"kraft","Himalayan Monal":"ai","Indian Pitta":"jade","Nicobar Pigeon":"jade","Elephant Hawk-moth":"sakura","Peacock Butterfly":"beni","Zebra Longwing":"kuro","Banded Demoiselle":"ai","Bird of Paradise":"gold","Siamese Fighting Fish":"beni","Common Starfish":"kraft","Caribbean Hermit Crab":"kraft","Fire Salamander":"kuro","Bohemian Waxwing":"kraft","Ruby-throated Hummingbird":"jade","Grey Crowned Crane":"washi","Sarus Crane":"washi","Ring-tailed Lemur":"washi","Rafflesia":"beni"}
ACCENT.update({"Bird of Paradise":"ai","Ocellaris Clownfish":"kozo","Guineafowl Puffer":"kozo","Atlantic Puffin":"beni","European Robin":"beni","Barn Swallow":"beni","Himalayan Monal":"jade","Zebra Longwing":"gold","Fire Salamander":"gold","Eurasian Bullfinch":"beni","Ruby-throated Hummingbird":"beni","Grey Crowned Crane":"gold","Sarus Crane":"beni","Painted Stork":"sakura","Bald Eagle":"kozo"})
def paper(o):
    n=o["name"]
    if n in OVERRIDE: return OVERRIDE[n]
    if n=="Plains Zebra": return "kozo"
    for tok,keys in PAPER_RULES:
        if any(k in n for k in keys): return tok
    return DEFAULT[o["family"]]

FIELD_NOTES={  # drafts; every note must pass a primary-source fact check before build (B5)
 "Red-crowned Crane":"In Japan, a thousand folded cranes are traditionally made as a wish for recovery or peace.",
 "Blue Morpho":"Its wings hold no blue pigment. The colour comes from microscopic structure that scatters light.",
 "Sacred Lotus":"Lotus seeds recovered from an old lakebed in China germinated after roughly 1,300 years.",
 "Red-eyed Tree Frog":"Flashes its red eyes and orange feet to startle a predator, then leaps away.",
 "Arctic Tern":"Migrates between the Arctic and Antarctic every year, seeing more daylight than any other animal."}

rows=[]
for i,o in enumerate(north):
    d=dates[i]; r=random.Random(o["name"])
    rows.append({"fold_no":i+1,"fold_id":f"No. {i+1:03d}","north_date":d.strftime("%d %b"),"south_date":south_date[o["name"]].strftime("%d %b"),
        "name":o["name"],"family":o["family"],"native_region":o["meta"],
        "peak_bloom_month_north":o.get("month",""),
        "paper_primary":paper(o),"paper_accent":ACCENT.get(o["name"],""),"pose":pose(o,r),
        "anchor":NOTES.get(i,""),"field_note_draft":FIELD_NOTES.get(o["name"],""),"provenance":""})
json.dump(rows,open("/home/claude/out/catalogue/orihon_almanac_2028.json","w"),indent=1,ensure_ascii=False)
with open("/home/claude/out/catalogue/orihon_almanac_2028.csv","w",newline="") as f:
    w=csv.DictWriter(f,fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
# checks
from collections import Counter; import itertools
print(Counter(r["family"] for r in rows))
print("max family run north", max(len(list(g)) for _,g in itertools.groupby(r["family"] for r in rows)))
print("max family run south", max(len(list(g)) for _,g in itertools.groupby(o["family"] for o in south)))
bad=[r["name"] for r in rows if r["family"]=="Flower" and datetime.datetime.strptime(r["north_date"]+" 2028","%d %b %Y").month!=r["peak_bloom_month_north"]]
print("flowers off-month", bad)
print("papers", Counter(r["paper_primary"] for r in rows))
for n in ["Red-crowned Crane","Red-eyed Tree Frog","Arctic Tern","Blue Morpho","Sacred Lotus","Common Kingfisher"]:
    r=next(x for x in rows if x["name"]==n); print(n, r["fold_id"], r["north_date"], r["south_date"], r["paper_primary"], r["pose"])

ALLOWED_LAND={"seated","mid-stride","head turned","curled","standing"}
for r in rows:
    if any(k in r["name"] for k in MARINE): assert r["pose"] in("swimming","turning","gliding"),r
    if any(k in r["name"] for k in FLIGHTLESS): assert r["pose"] in("standing","mid-stride","head turned"),r
    if r["name"].endswith(" Ant"): assert "wings" not in r["pose"],r
print("pose CI ok")
sa=[r for r in rows if any(k in r["native_region"] for k in("South Asia","Himalaya","Andaman"))]
print("south_asia_himalaya_any", len(sa))
