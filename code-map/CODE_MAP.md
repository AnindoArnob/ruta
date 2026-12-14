# Code map — /data/data/com.termux/files/home/ruta

Generated: 2026-12-14 05:53 by brain/tools/code-map.sh (ctags + ArchMAP + Graphify, all local, code-only).

## Tools
- ctags: FAILED (see ctags output above)
- ArchMAP: ok (0 nodes, 0 edges -> archmap.json; note: no Kotlin support)
- Graphify: ok (774 nodes, 1938 edges -> graphify-out/graph.json, code-only, no LLM)
- .graphifyignore: already existed
- Graphify git hook: installed (graph auto-rebuilds after every commit)

## How to use
- Definitions/structure (any language incl. Kotlin): grep tags.jsonl.
- File dependencies/cycles (non-Kotlin): archmap.json, or: archmap explain <file>
- Call graph / architecture questions: graphify query "..." / graphify explain "<symbol>" (in the project dir), or read graphify-out/GRAPH_REPORT.md.
- Refresh after big changes: re-run this script (code-map.sh <project>).
