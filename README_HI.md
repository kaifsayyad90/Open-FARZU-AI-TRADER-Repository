# FARZU AI TRADER — Android + Backend starter

यह एक native Android (Jetpack Compose) starter और Node.js backend है।

## अभी क्या काम करता है
- Android app से backend health और signal fetch
- Mudrex Futures public OHLCV candles से EMA/RSI/volume आधारित LONG / SHORT / WAIT analysis
- Entry reference, ATR-based illustrative SL/TP और risk sizing preview
- Confirm Trade button फिलहाल **LOCKED** है: कोई live order नहीं भेजा जाता

## Live trading अभी क्यों locked है?
Mudrex API में sandbox/test environment नहीं है। Authenticated order request असली account पर वास्तविक order बना सकती है। इसलिए यह starter बिना production review, API credentials, leverage/contract validation और explicit live enablement के order नहीं भेजता।

## Android app चलाना
1. Android Studio में `android` folder खोलें।
2. Gradle sync होने दें।
3. `app/build.gradle.kts` में `API_BASE_URL` को अपने HTTPS backend URL से बदलें।
4. Android device पर Run करें।

## Backend चलाना
Node.js 20+ चाहिए:
```bash
cd backend
npm install
npm start
```
Local test: `http://localhost:8080/health`

Android emulator के लिए local backend URL `http://10.0.2.2:8080/` होता है। Real phone के लिए same Wi-Fi पर computer का LAN IP use करें; production में HTTPS domain अनिवार्य रखें।

## अगला production चरण
- Mudrex API key/secret केवल backend secret manager में रखें; Android app में कभी नहीं।
- Mudrex KYC + TOTP 2FA और API key generation.
- Contract metadata (`min_contract`, `quantity_step`, `price_step`, `min_notional_value`) और exact INR margin rules validate करें।
- User के Mudrex account में per-symbol leverage manually verify/set करें; 10x hard ceiling enforce करें।
- ₹20 max planned risk position sizing में fees, slippage, INR/USDT hedge rate और liquidation buffer सहित लागू करें।
- One-time approval nonce, expiry, idempotency, open-position checks, order-status reconciliation और emergency disable implement/test करें।
- केवल तब live order route enable करें जब account owner खुद production approval दे।

यह investment advice या guaranteed-profit bot नहीं है। Signals नियम-आधारित indicators हैं, भविष्यवाणी नहीं।
