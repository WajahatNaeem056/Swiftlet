# Moves the COUI menu's checkbox from the start of a row to after its name.
import re, sys
p = sys.argv[1] + "/coui/src/main/java/com/itos/coui/menu/Menu.kt"
s = open(p, encoding="utf-8").read()
block = re.search(r" +item\.checked\?\.let \{ checked ->\n +Checkbox\(\n.*?\n +\)\n +Spacer\(modifier = Modifier\.width\(CouiMenuItemIconSpacing\)\)\n +\}\n", s, re.S)
assert block, "checkbox block not found"
moved = block[0].replace("            Spacer(modifier = Modifier.width(CouiMenuItemIconSpacing))\n", "")
moved = moved.replace("            Checkbox(", "            Spacer(modifier = Modifier.width(CouiMenuItemIconSpacing))\n            Checkbox(")
s = s.replace(block[0], "")
anchor = "        if (item.children.isNotEmpty()) {\n            Spacer(Modifier.width(CouiMenuItemIconSpacing))"
assert s.count(anchor) == 1, "anchor not found"
open(p, "w", encoding="utf-8").write(s.replace(anchor, moved + anchor))
