# Classical Cipher Learning Toolkit

A Java project that implements three classical ciphers, compares them, and shows live why they are not safe for modern security. A small Java web server runs the ciphers and the attacks, and a website shows the results.

![Home page](docs/home.jpg)

## Objectives

1. **Encrypt and decrypt in Java.** Caesar, monoalphabetic substitution and Vigenère, each a class behind a shared `Cipher` interface.
2. **Compare the ciphers.** One message through all three, with letter-frequency charts and the index of coincidence.
3. **Show why classical ciphers fail.** Brute force on Caesar, frequency analysis on substitution, and key-length detection plus per-column frequency analysis on Vigenère, with measured times.

![Breaking a Vigenère cipher](docs/break.jpg)

## How it works

```
Browser (HTML, CSS, JS)  --POST /api/...-->  Java server (WebServer)  -->  CaesarCipher, SubstitutionCipher,
  pages + 3D background  <------ JSON ------                               VigenereCipher, Analyzer, Attacks
```

All cipher and attack code is Java. The website only collects input and draws the answers. The background animation is a Three.js scene bundled in `web/js/scene.js`; its readable source is in `scene-src/` if you included it.

## Run it on your computer

You need a JDK (version 17 or newer; the project was written with 21).

```
javac -d out src/*.java
java -cp out WebServer
```

Then open <http://localhost:8080>. In VS Code you can also press Run above `main` in `WebServer.java`.

The server finds the `web` folder next to `src`. Everything, including fonts and the 3D library, is inside this repository, so it works without internet.

## Project layout

```
src/   Java: ciphers, attacks, WebServer and WebApi (the JSON endpoints)
web/   the website: five pages, style.css, js/, fonts/
docs/  screenshots used in this README
```

## API

All endpoints take a form-encoded `POST` and answer with JSON. Errors come back as `{"error": "..."}` with status 400.

| Endpoint | Purpose | Main fields |
|---|---|---|
| `/api/crypt` | Encrypt or decrypt | `cipher`, `key`, `text`, `mode` |
| `/api/compare` | One message through all three ciphers, with letter counts | `text`, `shift`, `keyword`, `subkey` |
| `/api/attack` | Encrypt with a secret key, then break it without the key | `cipher`, `key` (optional), `text` |
| `/api/randomkey` | A random substitution key | none |

Messages are limited to 5000 characters and must use plain English letters (A to Z).

## Hosting

The website is static and the back end is Java, so they can live in two places.

- **Whole project in one place (simplest).** Any host that runs Docker can use the included `Dockerfile`. The server reads the `PORT` variable that hosting platforms set.
- **Website on Vercel, Java elsewhere.** Vercel does not run Java itself. Deploy the Dockerfile to a Java-friendly host, then put that address in `vercel.json` (replace `REPLACE-WITH-YOUR-JAVA-SERVER.example.com`). Vercel will serve the `web` folder and forward `/api/...` requests to the Java server.

## Credits

- [three.js](https://threejs.org) (MIT license) for the 3D background.
- Fonts Sora, Instrument Serif and JetBrains Mono (SIL Open Font License 1.1), served from `web/fonts`.
