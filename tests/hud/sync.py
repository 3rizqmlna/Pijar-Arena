from pathlib import Path
a=Path("src/id/pijar/game/MainActivity.java").read_text()
p=Path("tmp/render/Test.java")
s=p.read_text()
s=s[:s.index('    // Shared with the renderer.')] + a[a.index('    // Shared with the renderer.'):a.index('    // End of renderer helpers.')] +s[s.index('    boolean choosing=false'):]
p.write_text(s)
