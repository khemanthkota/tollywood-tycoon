"""Guard the extracted multiplayer game modules against dependencies on the hosting transport."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
files = [
    "auction/AuctionRules.kt", "auction/AuctionLotState.kt", "auction/AuctionContestant.kt",
    "codewords/CodewordsRules.kt", "codewords/CodewordsRoundState.kt", "codewords/CodewordsRoster.kt",
    "trivia/TriviaQuestions.kt", "trivia/TriviaSelector.kt", "trivia/TriviaRoundRules.kt", "trivia/TriviaRoundState.kt", "trivia/TriviaScoreCard.kt",
]
for rel in files:
    module, filename = rel.split("/")
    body = (root / "engines" / module / "src/main/kotlin/com/cinematycoonbid/game" / filename).read_text()
    assert not (root / "app/src/main/java/com/cinematycoonbid/game" / rel).exists(), rel
    assert not re.search(r"^\s*import\s+(android\.|androidx\.|org\.java_websocket\.|fi\.iki\.elonen\.)", body, re.M), rel
    assert not re.search(r"\b(LocalPartyServer|WebSocketServer|NanoHTTPD|InetSocketAddress)\b", body), rel
for module in ("auction", "codewords", "trivia"):
    build = (root / "engines" / module / "build.gradle.kts").read_text()
    assert "libs.plugins.kotlin.jvm" in build, module
    assert not re.search(r"project\s*\(|com\.android|androidx|java-websocket|nanohttpd", build), module
    assert f'":engines:{module}"' in (root / "settings.gradle.kts").read_text(), module
    assert f'implementation(project(":engines:{module}"))' in (root / "app/build.gradle.kts").read_text(), module
print(f"Verified {len(files)} independent game-engine source boundaries.")
