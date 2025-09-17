const bcrypt = require('bcryptjs');

const password = 'password123';
const hash = bcrypt.hashSync(password, 10);
console.log(`BCrypt hash for '${password}': ${hash}`);

// Verify it works
const isValid = bcrypt.compareSync(password, hash);
console.log(`Verification test: ${isValid}`);