export function parseComparison(value, editions) {
  const requested = (value || '').split(',');
  return editions.map(edition => edition.id).filter(id => value === 'all' || requested.includes(id));
}

export function configureComparisonPicker(picker, editions, onChange) {
  const options = picker.querySelector('.compare-options');
  options.replaceChildren();

  function addCheckbox(value, labelText) {
    const label = document.createElement('label');
    const input = document.createElement('input');
    input.type = 'checkbox';
    input.value = value;
    label.append(input, ' ' + labelText);
    options.append(label);
    return input;
  }

  const all = editions.length > 1 ? addCheckbox('all', 'Todas as edições') : null;
  const inputs = editions.map(edition => addCheckbox(edition.id, edition.edicao));
  options.onchange = event => {
    if (event.target === all) {
      for (const input of inputs) input.checked = all.checked;
    }
    onChange(inputs.filter(input => input.checked).map(input => input.value));
  };

  return ids => {
    for (const input of inputs) input.checked = ids.includes(input.value);
    if (all) {
      all.checked = ids.length === inputs.length;
      all.indeterminate = ids.length > 0 && !all.checked;
    }
  };
}

export function addRemoveComparisonButton(header, edition, remove) {
  let actions = header.querySelector('.chapter-header-actions');
  if (!actions) {
    actions = document.createElement('div');
    actions.className = 'chapter-header-actions';
    header.append(actions);
  }
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'ver-original-btn compare-undo-btn';
  button.textContent = '✕ Desfazer comparação';
  button.setAttribute('aria-label', 'Desfazer comparação com ' + edition.edicao);
  button.onclick = () => remove(edition.id);
  actions.append(button);
}
