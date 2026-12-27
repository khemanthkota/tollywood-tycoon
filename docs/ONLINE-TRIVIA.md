# Online Trivia review build

From the Android Games screen, choose **Play Online → Trivia**. The existing **Wi-Fi, Hotspot & TV Party** still opens the LAN lobby. The online room uses a test Worker and one Durable Object per room. It has a 20-player limit and a separate organizer seat. Guests open the invite in their browser, enter a name and tap **Ready**. The link and QR contain the room code only.

The Worker selects from the app's current bank with its shared selector, keeps room history between rounds, and scores each correct answer at 100 points. It allows one answer per seat and question. Host actions are authenticated separately from guest actions. Correct indices are sent after reveal. The server automatically reveals on timeout and advances eight seconds later, as in LAN Trivia. A host can also reveal or advance manually. If the host stops checking in for 12 seconds, the room clock pauses and the same host can resume it. Idle rooms expire after one hour.

## Run on Windows

Install Node.js 22.12 or newer and Android Studio if building the Android debug APK. Use PowerShell from the repository root.

```powershell
node online-trivia/prepare.mjs
node --test online-trivia/room.test.mjs
npx --yes wrangler@4.54.0 dev --config online-trivia/wrangler.test.toml --local --ip 127.0.0.1 --port 8795
```

In another PowerShell window:

```powershell
node --test online-trivia/worker.test.mjs
.\gradlew.bat :app:assembleDebug -PsideBySideDebug=true
```

Open `http://127.0.0.1:8795/?host=1` to host from a desktop browser, then open the invite in a separate browser profile. In the debug Android emulator, the equivalent server URL is `http://10.0.2.2:8795`. Use a reachable HTTPS test origin for guests on another device.

## Laptop on Wi-Fi, phone on mobile data

Run Wrangler locally as above. For a temporary cross-network test, install `cloudflared`, then run the following command in a second PowerShell window. This exposes the local **test** server while the tunnel is running. Use test names and close the tunnel when finished.

```powershell
cloudflared tunnel --url http://127.0.0.1:8795
```

1. Keep the laptop on Wi-Fi. Open the printed HTTPS URL with `?host=1` and create a room.
2. Turn Wi-Fi off on the guest phone. Open the **guest invite URL** on mobile data, join, and tap **Ready**. A second browser profile can supply another player.
3. Start the round. Answer, reveal, record the score, reload the guest page, then reconnect and confirm the score is retained. Close the laptop host tab for at least 12 seconds mid-question, confirm the guest sees the pause, then reopen the same host URL in the same browser profile.
4. Repeat with an Android host using **Play Online → Trivia**, paste the same HTTPS origin, and scan its QR from the guest phone. The standalone desktop host is a test aid.
5. Play an Offline Wi-Fi Trivia round and open the existing TV display as a regression check.

For a future shared sandbox, the Android screen accepts `https://cinema-tycoon-online-trivia-test.<account>.workers.dev` and temporary `*.trycloudflare.com` origins. No Worker was deployed. The generated bank stays server-side. There are no Cloudflare credentials in the configuration. Guest and organizer session tokens are stored locally by their own clients. Public operation would require separate review of abuse controls, quotas and recovery expectations.
