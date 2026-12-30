const checkedFields = '#username, #password, #password-new, #password-confirm';

function findProblem(field, messages) {
  const isPassword = field.id !== 'username';
  if ((isPassword ? field.value : field.value.trim()) === '') {
    return messages.getAttribute(`data-${field.id}`);
  }
  if (field.id === 'password-new' && field.value.length < Number(messages.dataset.minimumLength ?? 0)) {
    return messages.dataset.tooShort;
  }
  if (field.id === 'password-confirm' && field.value !== document.getElementById('password-new').value) {
    return messages.dataset.different;
  }
  return null;
}

function showProblem(field, problem) {
  const container = document.getElementById(`input-error-container-${field.id}`);
  const message = document.createElement('p');
  message.id = `field-error-${field.id}`;
  message.className = 'field-error';
  message.textContent = problem;
  container.replaceChildren(message);
  field.setAttribute('aria-invalid', 'true');
  field.setAttribute('aria-describedby', message.id);
}

function clearProblem(field) {
  document.getElementById(`field-error-${field.id}`)?.remove();
  field.removeAttribute('aria-invalid');
  field.removeAttribute('aria-describedby');
}

// Pendant la capture : un envoi refusé ne doit pas atteindre Keycloak, qui désactiverait le bouton.
document.addEventListener(
  'submit',
  (event) => {
    const messages = document.getElementById('form-messages');
    const fields = [...event.target.querySelectorAll(checkedFields)];
    if (!messages || fields.length === 0) {
      return;
    }
    const invalidFields = fields.filter((field) => {
      const problem = findProblem(field, messages);
      if (problem) {
        showProblem(field, problem);
      } else {
        clearProblem(field);
      }
      return problem;
    });
    if (invalidFields.length > 0) {
      event.preventDefault();
      event.stopPropagation();
      invalidFields[0].focus();
    }
  },
  { capture: true },
);

document.addEventListener('input', ({ target }) => {
  if (document.getElementById(`field-error-${target.id}`)) {
    clearProblem(target);
  }
});
