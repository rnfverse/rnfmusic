// RnfMusic sign-in codes, run as a Google Apps Script web app under the Firebase project owner's account.
// The code is made and checked here, so the app never knows the right answer.

const PROJECT_ID = 'rnf-music';
const API = 'https://identitytoolkit.googleapis.com/v1/projects/' + PROJECT_ID + '/';
const MINUTES = 10;
const MAX_TRIES = 5;

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(20000);
    const request = JSON.parse(e.postData.contents);
    const email = String(request.email || '').trim().toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return reply({ error: 'That email address is not valid.' });
    if (request.action === 'send') return reply(send(email));
    if (request.action === 'verify') return reply(verify(email, String(request.code || '')));
    return reply({ error: 'Unknown request.' });
  } catch (error) {
    console.error(error);
    return reply({ error: 'The code service failed. Try again.' });
  } finally {
    lock.releaseLock();
  }
}

function send(email) {
  const cache = CacheService.getScriptCache();
  if (cache.get('wait:' + email)) return { error: 'Wait a minute before asking for another code.' };
  // At most five codes an hour for one address.
  const count = Number(cache.get('count:' + email) || 0);
  if (count >= 5) return { error: 'Too many codes. Try again in an hour.' };
  cache.put('wait:' + email, '1', 60);
  cache.put('count:' + email, String(count + 1), 3600);

  // The answer is the same whether or not the account exists, so nobody can test which emails are registered.
  const found = admin('accounts:lookup', { email: [email] }).users;
  if (found && found.length) {
    const random = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, Utilities.getUuid());
    const number = ((random[0] & 255) * 65536 + (random[1] & 255) * 256 + (random[2] & 255)) % 1000000;
    const code = ('000000' + number).slice(-6);
    cache.put('code:' + email, JSON.stringify({ hash: hash(email, code), tries: 0 }), MINUTES * 60);
    MailApp.sendEmail({
      to: email,
      name: 'RnfMusic',
      subject: code + ' is your RnfMusic code',
      htmlBody: '<p>Your RnfMusic sign-in code is</p><h1 style="letter-spacing:6px">' + code + '</h1>' +
        '<p>It works for ' + MINUTES + ' minutes. If you did not ask for it, ignore this email.</p>',
    });
  }
  return { ok: true };
}

function verify(email, code) {
  const cache = CacheService.getScriptCache();
  const saved = JSON.parse(cache.get('code:' + email) || 'null');
  if (!saved) return { error: 'That code has expired. Ask for a new one.' };
  if (saved.hash !== hash(email, code)) {
    saved.tries++;
    if (saved.tries >= MAX_TRIES) cache.remove('code:' + email);
    else cache.put('code:' + email, JSON.stringify(saved), MINUTES * 60);
    return { error: 'Wrong code.' };
  }
  cache.remove('code:' + email);
  // A one-time Firebase sign-in link, returned to the app instead of being emailed.
  const link = admin('accounts:sendOobCode', {
    requestType: 'EMAIL_SIGNIN',
    email: email,
    returnOobLink: true,
    canHandleCodeInApp: true,
    continueUrl: 'https://' + PROJECT_ID + '.firebaseapp.com',
  }).oobLink;
  return { link: link };
}

function hash(email, code) {
  return Utilities.base64Encode(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, email + ':' + code));
}

function admin(method, body) {
  const response = UrlFetchApp.fetch(API + method, {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: 'Bearer ' + ScriptApp.getOAuthToken() },
    payload: JSON.stringify(body),
    muteHttpExceptions: true,
  });
  if (response.getResponseCode() !== 200) throw new Error(method + ': ' + response.getContentText());
  return JSON.parse(response.getContentText());
}

function reply(data) {
  return ContentService.createTextOutput(JSON.stringify(data)).setMimeType(ContentService.MimeType.JSON);
}

// Run this once from the editor to grant the permissions.
function authorise() {
  console.log(admin('accounts:lookup', { email: [Session.getEffectiveUser().getEmail()] }));
  console.log(MailApp.getRemainingDailyQuota() + ' emails left today');
}
