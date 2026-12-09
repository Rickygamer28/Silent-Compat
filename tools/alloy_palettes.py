"""Colors of the alloy parents, for the alloy ingot textures (alloy_art.py).

Each ramp holds six shades from dark to light, sampled from the parent item's own texture (only the colors: no
pixels or shapes are kept), plus its most vivid color (accent) and the signature detail its texture has (Fiery's
glowing outline, starmetal's stars, ...), which the alloy shows where it sits on that metal's ingot (alloy_art.DETAILS).
"""

PARENTS = {
    "andesite_alloy": (["2B3635", "4A5451", "5E6963", "829789", "C9CABA", "CECFC0"], "829789", None),
    "certus_quartz": (["294057", "3C5F80", "3C5F80", "7DA9D2", "ACE9FF", "F6FFFF"], "8ABBEF", None),
    "zanite": (["190838", "37136E", "6F34C4", "7A36E0", "C09FF1", "EBE6F2"], "7A36E0", None),
    "elementium": (["150136", "7A1892", "C543A8", "E084A5", "F5C7C4", "FFFBF9"], "C543A8", None),
    "supremium": (["700000", "840000", "990000", "CE0000", "D30000", "FF0000"], "FF0000", None),
    "prudentium": (["00350D", "004911", "006011", "00A319", "00AD1A", "00D61C"], "00D61C", None),
    "steeleaf_ingot": (["1E3214", "1E3214", "1F3415", "446932", "52873A", "6DA25E"], "52873A", None),
    "mithrillium": (["05141B", "05171E", "0F2A34", "0A4B63", "3F8AA7", "70A6BA"], "358EB0", None),
    "nichrome": (["5B4B51", "69545B", "7E646D", "9F7E89", "FEC5DC", "FFE9FD"], "FEC4DB", None),
    "blazegold": (["23131B", "311E29", "5E2C3D", "AE5653", "E99053", "F6B06D"], "E99053", None),
    "ghost_ingot": (["102228", "102228", "4E6C65", "6595AB", "68E1B7", "C0FFC9"], "68E1B7", None),
    "charged_void_metal": (["000000", "170C24", "200D36", "1F1830", "30174F", "432469"], "432469", None),
    "neutronium": (["000000", "0A0A0A", "1F2020", "393B3B", "9FA3BC", "ACB0CB"], "AEB2CD", None),
    "infinity": (["3B0B72", "633452", "8562A2", "EE9EC5", "F3DC8D", "FFFBE9"], "FF00FF", None),
    "unobtainium_vibranium_alloy": (["2E237B", "432A94", "6C1CE1", "A82CE3", "26DE88", "73FFB9"], "6C1CE1", None),
    "awakened_supremium": (["704100", "844D00", "995900", "CE7800", "D37B00", "FF9400"], "FF9400", None),
    "fading_matter": (["3E3E3E", "474747", "4C4C4C", "5A5A5A", "868686", "8A8A8A"], "8A8A8A", None),
    "allthemodium": (["A92405", "CF5A13", "FF8B04", "FFC70C", "FFFF3E", "FFFFBA"], "FF8B04", None),
    "ancient_metal": (["4C1E15", "682E22", "945B31", "B98A3C", "DBB86A", "FFE69A"], "D0A953", None),
    "awakened_draconium": (["960000", "BD1E00", "D84200", "FF6A00", "FFC100", "FFF402"], "FFE000", None),
    "bedrockium": (["141414", "333333", "3D3D3D", "606060", "979797", "B5B5B5"], "B5B5B5", "grain"),
    "cursium": (["0A372D", "13584A", "166756", "26B295", "4AE1C1", "75FFE2"], "39D2B2", None),
    "dark_matter": (["150919", "1A091D", "2C1230", "37173E", "38173C", "38233A"], "3A173E", None),
    "dark_steel": (["1C1C1C", "2C2A2D", "363438", "5A565D", "6B676D", "8A858C"], "807882", None),
    "dawnstone": (["372710", "68481D", "9A662A", "F1983B", "FFCE78", "FFECC9"], "FFB648", None),
    "deorum": (["541E00", "924710", "A55814", "D69422", "F4D167", "FFE595"], "EBB02F", None),
    "draconium": (["060031", "2B005B", "4B187A", "7A44AF", "C694F3", "EFC4FF"], "4C0E80", None),
    "dragonsteel_ice": (["232232", "354058", "797979", "9A9CA8", "C6DAED", "FFFDED"], "3AFFC8", "ice_crystal"),
    "dragonsteel_lightning": (["0B0A1C", "423846", "797479", "D0B1CA", "EBB9DB", "FFFFFF"], "EBB9DB", "horns"),
    "dream_metal": (["1D1437", "2B214D", "434071", "7075B8", "B0AEEC", "D6C9F4"], "969BDF", None),
    "eclipse_alloy": (["040507", "101118", "252936", "36414F", "596F76", "6D9195"], "6D9195", None),
    "end_steel": (["54563A", "808056", "A3A572", "C1C686", "D9DB9E", "ECF0C6"], "DADE9B", None),
    "enderite": (["050006", "131114", "231925", "312B33", "70287C", "E758FF"], "D500F9", "veins"),
    "energized_steel": (["584834", "726148", "937B5D", "BA9566", "D2B78D", "DCD8AD"], "BA9566", None),
    "ferricore": (["1F353B", "2B464E", "53777E", "85B9B4", "E4FFF9", "FFFFFF"], "B3E8DE", None),
    "fiery_ingot": (["080606", "191313", "201616", "3C2323", "FBAD24", "FEFEEA"], "FBAD24", "rim"),
    "fluix": (["141223", "1A172F", "1C1A35", "262B54", "915DCD", "EF7CD8"], "FF80D7", None),
    "fluxite": (["2C1658", "2F175A", "531C8C", "6D2DA0", "AD75D1", "CD9BEA"], "7432A6", None),
    "gobber_end": (["0C132D", "172B4A", "235A72", "1FB2A3", "33D29C", "7EEDB0"], "33D29C", None),
    "gravitite": (["871F7E", "94228A", "AD2AA2", "C048B5", "E072D7", "F5D1F2"], "AD2AA2", "sheen"),
    "hallowed_gold": (["571C18", "A94F2D", "CD7122", "F7D85A", "FFF394", "FFF9C7"], "D97F28", None),
    "iesnium": (["4C6173", "678397", "64949D", "7AA8B1", "AFECEB", "EEF6F5"], "59A4A0", None),
    "ignitium": (["320505", "370605", "650F06", "C36500", "FDB52A", "FFFF84"], "FC9600", "stripes"),
    "insanium": (["320049", "40005E", "51007D", "6E00AD", "7100B2", "960CF2"], "960CF2", None),
    "knightly_ingot": (["333232", "4D4C4B", "6A735E", "A3B391", "C4D6AE", "E7FCCD"], "E7FCCD", None),
    "malignant_pewter": (["291438", "5C1E55", "5E4870", "C9A1D0", "ECCEF6", "FFEAF7"], "8108E5", "underglow"),
    "manasteel": (["160539", "1F20B9", "3A63DA", "67B9EE", "B5FFFC", "FFFFFF"], "3A63DA", None),
    "mithril": (["335160", "496C84", "7DACAF", "A0D4DE", "BDF3F3", "FFFFFF"], "99CDD9", None),
    "pyrium": (["2B1111", "491B10", "9C5E2C", "B9892E", "D6AF39", "FFFFFF"], "D6AF39", None),
    "quartz_enriched_iron": (["56544F", "82807B", "989691", "C6C5C3", "E6E6E5", "F8F8F8"], "8A8882", None),
    "red_matter": (["7B0606", "830606", "990707", "9F0707", "FDE940", "FFF391"], "FDE940", "rim"),
    "soul_stained_steel": (["2D2349", "4F396E", "8156A2", "CE7CEE", "EE8FFF", "FFC5E4"], "CE7CEE", None),
    "soularium": (["2E2820", "383227", "564A38", "6B5C46", "8B7455", "A7875E"], "AB8A60", None),
    "starmetal": (["04031C", "07062B", "070B4F", "002184", "0033AA", "4790EB"], "3299FF", "stars"),
    "terrasteel": (["001E11", "075120", "2BB93B", "6AE862", "CCFFB5", "FFFFFF"], "2BB93B", None),
    "thaumium": (["130F23", "1A152D", "4A3D71", "534480", "625197", "A99FCB"], "625197", None),
    "vibranium": (["0E3C78", "0F5C7A", "178287", "1BB38A", "26DE88", "73FFB9"], "26DE88", None),
    "vibrant_alloy": (["3C553F", "87A958", "D3EF80", "EDFD97", "F8FAAD", "FFFCDB"], "B8DE5C", "rim"),
    "void_metal": (["000000", "170C24", "200D36", "1F1830", "30174F", "432469"], "432469", None),
    "wrought_iron": (["161616", "252525", "272727", "323232", "454545", "565656"], "636363", None),
    "zeiton": (["10202C", "10202C", "1D4258", "2D6A86", "4FA3BD", "9BE3EE"], "4FA3BD", None),
}


# The colors of each parent's signature detail, sampled from its texture: the alloy draws the detail with these.
DETAIL_COLORS = {
    "dragonsteel_ice": {"D": "354058", "N": "44718E", "B": "399FBE", "C": "62D5DF", "M": "3AFFC8", "L": "B3FFE9",
                        "W": "FFFFFF"},
    "dragonsteel_lightning": {"P": "EBB9DB", "W": "FFFFFF", "G": "797479"},
    "enderite": {"E": "E758FF", "F": "E029FF", "V": "D500F9", "U": "9233A2", "K": "640F74"},
    "malignant_pewter": {"V": "8108E5", "R": "7E195F", "K": "291438"},
    "fiery_ingot": {"O": "FBAD24", "Q": "FB9624", "Y": "FFFA96", "W": "FEFFFF"},
    "red_matter": {"O": "FDE940", "Q": "EDDE5E", "Y": "FFF391", "W": "FFF391"},
    "vibrant_alloy": {"O": "E5FF81", "Q": "98AF58", "Y": "FAF9A9", "W": "FFFDE2"},
    "ignitium": {"A": "FC9600", "B": "FFF847", "H": "FFFF84"},
    "starmetal": {"S": "CDD1F2", "T": "3299FF"},
}

# ---- runtime fusion (AlloyFusionSource.java): built in game from the parents' own textures ----

# Where each parent's item texture is (read from the installed mod at load time; nothing is copied into this mod).
TEXTURES = {
    "allthemodium": "allthemodium:item/allthemodium_ingot", "ancient_metal": "cataclysm:item/ancient_metal_ingot",
    "awakened_draconium": "draconicevolution:item/components/awakened_draconium_ingot",
    "bedrockium": "excessive_utilities:item/bedrockium_ingot", "cursium": "cataclysm:item/cursium_ingot",
    "dark_matter": "projecte:item/matter/dark", "dark_steel": "enderio:item/dark_steel_ingot",
    "dawnstone": "embers:item/ingot_dawnstone", "deorum": "forbidden_arcanus:item/deorum_ingot",
    "draconium": "draconicevolution:item/components/draconium_ingot",
    "dragonsteel_ice": "iceandfire:item/dragonsteel_ice_ingot",
    "dragonsteel_lightning": "iceandfire:item/dragonsteel_lightning_ingot",
    "dream_metal": "voidinspire:item/dream_ingot", "eclipse_alloy": "justdirethings:item/eclipsealloy_ingot",
    "end_steel": "enderio:item/end_steel_ingot", "enderite": "cataclysm:item/enderite_ingot",
    "energized_steel": "powah:item/steel_energized", "ferricore": "justdirethings:item/ferricore_ingot",
    "fiery_ingot": "twilightforest:item/fiery_ingot", "fluix": "ae2:item/fluix_crystal", "fluxite": "oritech:item/fluxite",
    "gobber_end": "gobber2:item/gobber2_ingot_end", "gravitite": "aether:block/construction/enchanted_gravitite",
    "hallowed_gold": "malum:item/hallowed_gold_ingot", "iesnium": "occultism:item/iesnium_ingot",
    "ignitium": "cataclysm:item/ignitium_ingot", "insanium": "mysticalagradditions:item/insanium_ingot",
    "knightly_ingot": "twilightforest:item/knightmetal_ingot", "malignant_pewter": "malum:item/malignant_pewter_ingot",
    "manasteel": "botania:item/manasteel_ingot", "mithril": "irons_spellbooks:item/mithril_ingot",
    "pyrium": "irons_spellbooks:item/pyrium_ingot", "quartz_enriched_iron": "refinedstorage:item/quartz_enriched_iron",
    "red_matter": "projecte:item/matter/red", "soul_stained_steel": "malum:item/soul_stained_steel_ingot",
    "soularium": "enderio:item/soularium_ingot", "starmetal": "astralsorcery:item/starmetal_ingot",
    "terrasteel": "botania:item/terrasteel_ingot", "thaumium": "thaumaturge:item/ingot_thaumium",
    "vibranium": "allthemodium:item/vibranium_ingot", "vibrant_alloy": "enderio:item/vibrant_alloy_ingot",
    "void_metal": "thaumaturge:item/ingot_void", "wrought_iron": "twilightforest:item/wrought_iron_bar",
    "zeiton": "timevortex:item/zeiton_ingot",
    "prudentium": "mysticalagriculture:item/prudentium_ingot", "steeleaf_ingot": "twilightforest:item/steeleaf_ingot",
    "mithrillium": "thaumadditions:item/mithrillium_ingot", "nichrome": "immersive_mechanical:item/ingot_nichrome",
    "blazegold": "justdirethings:item/blazegold_ingot", "ghost_ingot": "iceandfire:item/ghost_ingot",
    "charged_void_metal": "voidinspire:item/charged_void_metal",
    "neutronium": "avaritia:item/resource/neutron/neutron_ingot",
    "infinity": "avaritia:item/resource/infinity/infinity_ingot",
    "unobtainium_vibranium_alloy": "allthemodium:item/unobtainium_vibranium_alloy_ingot",
    "awakened_supremium": "mysticalagriculture:item/awakened_supremium_ingot",
    "fading_matter": "projectexpansion:item/matter/fading",
    "andesite_alloy": "create:item/andesite_alloy", "certus_quartz": "ae2:item/certus_quartz_crystal",
    "zanite": "aether:item/materials/zanite_gemstone", "elementium": "botania:item/elementium_ingot",
    "supremium": "mysticalagriculture:item/supremium_ingot",
}

# Parents whose item isn't an ingot (a crystal, an orb, a block): another parent gives the alloy its ingot shape.
NON_INGOT = {"fluix", "fluxite", "red_matter", "dark_matter", "gravitite", "steeleaf_ingot", "fading_matter", "certus_quartz",
             "zanite"}

# Each signature extra: how to find its pixels on the metal's own texture (any rule matches: an optional box
# [x0, y0, x1, y1] in 16-pixel units, and minimum saturation, value and luminance), and what the alloy does with
# them: "copy" puts them on the alloy where they are on the metal (inside the alloy's shape, or also outside it for
# extras that stick out); "rim" colors the alloy's outline with them.
FUSION_DETAILS = {
    "dragonsteel_ice": {"mode": "copy", "protrude": True,
                        "rules": [{"box": [7, 0, 15, 11], "min_sat": 0.2, "min_lum": 60}]},
    "dragonsteel_lightning": {"mode": "copy", "protrude": True,       # the horns (its pink stripes are its color)
                              "rules": [{"min_lum": 175, "box": [0, 0, 15, 4]}]},
    "enderite": {"mode": "copy", "rules": [{"min_sat": 0.5, "min_val": 0.3}]},
    "malignant_pewter": {"mode": "copy", "rules": [{"min_sat": 0.6, "min_val": 0.35}]},
    "starmetal": {"mode": "copy", "rules": [{"min_lum": 150}]},
    "ignitium": {"mode": "copy", "rules": [{"min_lum": 175}]},
    "fiery_ingot": {"mode": "rim", "rules": [{"min_sat": 0.5, "min_val": 0.6}, {"min_lum": 225}]},
    "red_matter": {"mode": "rim", "rules": [{"min_lum": 140}]},
    "vibrant_alloy": {"mode": "rim", "rules": [{"min_lum": 215}]},
    "neutronium": {"mode": "rim", "rules": [{"min_lum": 150}]},                  # its pale glowing outline
    "infinity": {"mode": "copy", "rules": [{"min_sat": 0.35, "min_val": 0.4}]},  # its rainbow
}
