// ***********************************************************
// This example support/e2e.js is processed and
// loaded automatically before your test files.
//
// This is a great place to put global configuration and
// behavior that modifies Cypress.
//
// You can change the location of this file or turn off
// automatically serving support files with the
// 'supportFile' configuration option.
//
// You can read more here:
// https://on.cypress.io/configuration
// ***********************************************************

// Import commands.js using ES2015 syntax:
import './commands'

// Bỏ qua các lỗi JS không nghiêm trọng từ App (VD: Bootstrap Modal backdrop, ResizeObserver)
// Để Cypress không đánh rớt test một cách oan uổng
Cypress.on('uncaught:exception', (err, runnable) => {
  if (err.message.includes('ResizeObserver') || err.message.includes('backdrop') || err.message.includes('modal')) {
    return false; // Ngăn Cypress fail test
  }
  return true;
});