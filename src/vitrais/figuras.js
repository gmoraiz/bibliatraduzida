// Figuras das janelas e de alguns livros, apoiadas no peitoril.
// A ordem das peças é a ordem de pintura.
import { atos } from './atos.js';
import { evangelhos } from './evangelhos.js';
import { historicos } from './historicos.js';
import { poeticos } from './poeticos.js';
import { maiores } from './isaias.js';
import { paulinas } from './paulinas.js';
import { menores } from './profetas.js';
import { apocalipse } from './apocalipse.js';

export const figuras = {
  historicos, poeticos, maiores, menores,
  evangelhos, 'atos-dos-apostolos': atos, paulinas, apocalipse,
};
