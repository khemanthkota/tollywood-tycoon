// Auction state, network messages and local saves remain in crores.
const CineCredits = Object.freeze({
  thousands: crores => Math.round(Number(crores) * 100),
  crores: thousands => Number(thousands) / 100,
  format: crores => CineCredits.thousands(crores).toLocaleString('en-US') + 'K CC'
});
if (typeof module !== 'undefined') module.exports = CineCredits;
