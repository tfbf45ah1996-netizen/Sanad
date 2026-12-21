@echo off
setlocal
set "npm_config_legacy_peer_deps=true"
cd /d "%~dp0"
chcp 65001 >nul
echo Sanad - Cloudflare Workers Free
echo This will open Cloudflare sign-in, deploy your private worker and generate a new pairing code.
echo Use an eligible Workers Free account only. Do not enter billing details.
pause
call npx --yes wrangler@4 login
if errorlevel 1 goto fail
node setup.cjs
if errorlevel 1 goto fail
pause
exit /b 0
:fail
echo Setup incomplete. Check the message above and your account.
pause
exit /b 1

