// A <details> element stays open until its summary is clicked again.
// Close it on every other click, a menu choice included, so the page
// comes back from a PDF with the menu shut; close it on Escape too.
const picker = document.querySelector('.pdf-picker');

document.addEventListener('click', (event) => {
  if (!event.target.closest('.pdf-picker summary')) picker.open = false;
});

document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape') picker.open = false;
});
