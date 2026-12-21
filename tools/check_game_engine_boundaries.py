"""Guard the extracted multiplayer game modules against dependencies on the hosting transport."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1] / "app/src/main/java/com/cinematycoonbid/game"
files = [
    "auction/AuctionRules.kt", "auction/AuctionLotState.kt", "auction/AuctionContestant.kt",
    "codewords/CodewordsRules.kt", "codewords/CodewordsRoundState.kt", "codewords/CodewordsRoster.kt",
    "trivia/TriviaQuestions.kt", "trivia/TriviaRoundRules.kt", "trivia/TriviaRoundState.kt", "trivia/TriviaScoreCard.kt",
]
for rel in files:
    body = (root / rel).read_text()
    assert not re.search(r"^\s*import\s+(android\.|androidx\.|org\.java_websocket\.|fi\.iki\.elonen\.)", body, re.M), rel
    assert not re.search(r"\b(LocalPartyServer|WebSocketServer|NanoHTTPD|InetSocketAddress)\b", body), rel
print(f"Verified {len(files)} independent game-engine source boundaries.")
