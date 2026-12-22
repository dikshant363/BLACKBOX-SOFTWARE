# Development Guide (Beginner-Friendly)

## 1. Run Dev Studio
```sh
cd blackbox-dev-studio
npm start
```
Open `http://127.0.0.1:4310`.

## 2. Run Dev Studio Tests
```sh
cd blackbox-dev-studio
npm test
```

## 3. Before First Git Commit / Push
1. Set your real email (do NOT use `dikshant@example.com`):
   ```sh
   git config user.email "YOUR_EMAIL_OR_GITHUB_NOREPLY"
   ```
2. Review `git status` and diffs.
3. Work on branch `dev/studio-foundation` — never silently overwrite or force-push `main`.
