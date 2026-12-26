#!/bin/sh
# Check local Markdown links and GitHub-style headings in the project docs.
exec python3 - "$@" <<'PY'
import re
import sys
from pathlib import Path

errors = []
for name in sys.argv[1:] or ["README.md", "docs/MANUAL.md", "CREDITS.md"]:
    doc = Path(name)
    for link in re.findall(r'\]\(([^)]+)\)', doc.read_text()):
        if '://' in link:
            continue
        path, _, anchor = link.partition('#')
        target = doc.parent / path if path else doc
        if not target.exists():
            errors.append(f"{doc}: missing {link}")
        elif anchor:
            headings = re.findall(r'^#+ (.+)$', target.read_text(), re.M)
            if anchor not in {re.sub(r'[^\w -]', '', h.lower()).replace(' ', '-') for h in headings}:
                errors.append(f"{doc}: unknown heading {link}")
if errors:
    sys.exit('\n'.join(errors))
PY
