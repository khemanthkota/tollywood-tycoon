#!/usr/bin/env python3
"""Offline browser smoke tests for visual branch; uses real bundled pages and controls."""
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import Thread
from playwright.sync_api import sync_playwright, expect

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets"
ARTIFACTS = ROOT / "build/film-city-browser"
ARTIFACTS.mkdir(parents=True, exist_ok=True)

class QuietHandler(SimpleHTTPRequestHandler):
    def log_message(self, *args):
        pass

server = ThreadingHTTPServer(("127.0.0.1", 0), partial(QuietHandler, directory=str(ASSETS)))
Thread(target=server.serve_forever, daemon=True).start()
url = f"http://127.0.0.1:{server.server_port}/"
try:
    with sync_playwright() as p:
        browser = p.chromium.launch(headless=True)
        context = browser.new_context(viewport={"width": 360, "height": 800}, reduced_motion="reduce")
        page = context.new_page()
        page.set_default_timeout(10000)
        errors = []
        page.on("pageerror", lambda error: errors.append(str(error)))
        page.route("**/*", lambda route: route.continue_() if route.request.url.startswith(url) else route.abort())

        def open_page(name):
            page.goto(url + name)
            page.evaluate("document.documentElement.dataset.cinemaTheme='FILM_CITY';document.documentElement.dataset.cinemaLighting='on'")

        open_page("index.html")
        page.locator("#welcomeNext").click()
        expect(page.locator("#playersStep")).to_be_visible()
        page.locator("#playersNext").click()
        expect(page.locator("#industryStep")).to_be_visible()
        expect(page.locator(".industry-card")).to_have_count(7)
        assert page.locator(".industry-card").evaluate_all(
            "(cards) => cards.every(card => getComputedStyle(card, '::before').backgroundImage.includes('film-city-industry-'))"
        )
        page.screenshot(path=str(ARTIFACTS / "auction-industries.png"), full_page=True)
        page.locator(".industry-card").first.click()
        expect(page.locator("#settingsPage")).to_be_visible()
        page.screenshot(path=str(ARTIFACTS / "auction-setup.png"), full_page=True)
        page.locator("#nextSetup").click()
        expect(page.locator("#auctionPage")).to_be_visible()
        page.locator("#revealNextBottom").click()
        expect(page.locator("#profileFeature")).to_be_visible()
        page.locator("#introStart").click()
        expect(page.locator("#timerCall")).to_contain_text("Going once")
        page.locator("#quickBidders [data-bid='0']").click()
        expect(page.locator("#highestBidder")).to_contain_text("Player 1")
        page.locator("#quickBidders [data-bid='1']").click()
        expect(page.locator("#highestBidder")).to_contain_text("Player 2")
        page.screenshot(path=str(ARTIFACTS / "auction-live.png"), full_page=True)
        page.locator("#closeAuction").click()
        expect(page.locator("#highestBidder")).to_contain_text("Sold to Player 2")
        page.screenshot(path=str(ARTIFACTS / "auction-sold.png"), full_page=True)
        page.locator("#revealNextBottom").click()
        expect(page.locator("#highestBidder")).to_contain_text("No bids yet")

        open_page("trivia.html")
        page.locator("#start").click()
        # Chronology comparisons have two choices, timeline questions three, other formats four.
        # Exercise a complete round without constraining the random question format.
        for question_number in range(1, 11):
            expect(page.locator("#number")).to_contain_text(f"Question {question_number} of")
            answers = page.locator("#answers .answer")
            expect(answers.first).to_be_visible()
            assert 2 <= answers.count() <= 4, f"Unexpected choice count: {answers.count()}"
            if question_number == 2:
                page.screenshot(path=str(ARTIFACTS / "trivia.png"), full_page=True)
            answers.first.click()
            expect(page.locator("#answers .answer.good")).to_have_count(1)
            expect(page.locator("#next")).to_be_visible()
            page.locator("#next").click()
        expect(page.locator("#finish")).to_be_visible()
        expect(page.locator("#result")).to_contain_text("/ 10")

        open_page("cinema-codewords.html")
        page.locator("#new").click()
        expect(page.locator("#board .tile")).to_have_count(25)
        expect(page.locator("#board .tile.red, #board .tile.blue, #board .tile.assassin")).to_have_count(0)
        # A captain must explicitly confirm the screen is private; Playwright otherwise dismisses it.
        page.once("dialog", lambda dialog: dialog.accept() if dialog.type == "confirm" and "hidden from guessers" in dialog.message else dialog.dismiss())
        page.locator("#captain").click()
        expect(page.locator("#keyNotice")).to_be_visible()
        expect(page.locator("#board .tile.assassin")).to_have_count(1)
        page.locator("#captain").click()
        expect(page.locator("#board .tile.assassin")).to_have_count(0)
        before = page.locator("#turn").inner_text()
        page.locator("#end").click()
        assert page.locator("#turn").inner_text() != before
        page.screenshot(path=str(ARTIFACTS / "codewords.png"), full_page=True)

        for name in ("party-modes.html", "multiplayer.html", "trivia-lan.html", "codewords-lan.html"):
            open_page(name)
            expect(page.locator("main")).to_be_visible()
        page.set_viewport_size({"width": 1280, "height": 720})
        open_page("tv.html")
        expect(page.locator("#setup")).to_be_visible()
        page.screenshot(path=str(ARTIFACTS / "tv-setup.png"), full_page=True)
        assert not errors, "; ".join(errors)
        browser.close()
        print("Auction setup, trivia navigation, codewords private view/end-turn, and LAN/TV setup smoke checks passed.")
finally:
    server.shutdown()
