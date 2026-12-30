// Igreja de São Lourenço, Cincinnati. Medalhões de Emil Frei Art Glass Co.
// Traço sobre as fotografias de Nheyob (CC0). Fontes em /creditos/#evangelistas.
import { Vitral, circ, mover, poli } from './vidro.js';

const mateusMarcos = new URL('./evangelistas-mateus-marcos.webp', import.meta.url).href;
const lucasJoao = new URL('./evangelistas-lucas-joao.webp', import.meta.url).href;

// O florão acima e abaixo do aro segue os lírios azuis do vitral.
function florao(v, g) {
  const virar = d => mover(d, { g, cx: 190, cy: 290 });
  const par = (cor, d) => v.vidro(cor, virar(d), virar(mover(d, { espelho: true, cx: 190 })));
  par('ou2', 'M190 86C118 51 93 118 46 100Q56 120 84 119Q50 133 36 115Q26 145 63 164L190 129Z');
  par('az1', 'M190 101C155 59 119 86 94 99C126 99 106 135 57 131Q69 171 151 119Z');
  par('ce3', 'M190 83Q176 35 148 40Q115 69 93 70Q108 88 143 66Q166 61 190 96Z');
  v.vidro('ou3', virar('M190 4L218 31Q193 43 190 74Q187 43 162 31Z'));
  v.vidro('ru2', virar(poli([190, 69], [207, 86], [190, 109], [173, 86])));
}

function mateus(v) {
  v.vidro('az1', 'M34 289Q42 248 130 241L206 464L97 439Z');
  v.vidro('ru2', 'M135 232Q269 221 281 305L314 405L246 445Z');
  v.vidro('ve3', 'M130 247Q213 304 249 438L209 458Q121 313 130 247Z');
  v.tinta('M87 252Q68 351 111 410M107 250Q113 358 152 427M199 292L263 382');
  v.vidro('ma1', 'M133 242Q112 211 142 175Q185 133 233 185L244 218L234 234Q263 302 199 304L171 262Z');
  v.vidro('pe2', 'M132 246Q166 238 153 215L165 209Q163 178 208 177Q242 176 235 207L244 225L224 223Q192 205 175 240L196 271Z');
  v.tinta('M175 200L203 198M188 206L199 205M222 201L234 202M218 205L223 220L213 221M193 239L225 238M206 252L214 286M152 186L136 218');
  v.vidro('br1', 'M125 399Q167 406 211 450Q135 428 125 399Z');
  v.vidro('pe2', 'M147 453Q182 418 219 452L212 463H143Z');
}

function marcos(v) {
  v.vidro('az2', 'M25 370Q35 256 136 245L211 441L102 454Z');
  v.vidro('ru1', 'M67 359L124 241Q284 223 304 299L341 381L237 450Z');
  v.tinta('M88 262Q50 324 125 394M63 295Q53 376 112 409M260 264Q268 314 293 340');
  v.vidro('ma2', 'M140 264Q119 228 153 184Q197 140 246 197L249 235L226 275Q237 326 164 352Q133 336 143 301Z');
  v.vidro('pe3', 'M159 259Q148 227 177 234Q177 198 201 203L235 217Q230 248 206 260Q180 240 159 259Z');
  v.tinta('M181 227L196 233M207 235L222 240M203 233L196 250H204M177 278L199 281M156 291Q153 312 177 330M203 291L185 327M155 215Q161 191 191 190');
  v.vidro('ma1', 'M113 418L147 354Q198 345 265 364L342 346L300 407L243 428Z');
  v.vidro('br2', 'M147 354Q209 332 265 358Q302 334 342 346Q285 356 265 369Q193 346 147 354Z');
  v.vidro('pe2', 'M294 395Q248 415 207 382L222 367L245 371L232 351L270 368L311 367Z');
  v.tinta('M226 377L265 389M253 402L231 391');
}

function lucas(v) {
  v.vidro('ru2', 'M39 340Q37 280 149 266L251 435L85 436Z');
  v.vidro('az1', 'M140 349L255 264Q356 278 343 388L242 435Z');
  v.tinta('M90 294L104 409M79 342L55 369M312 300L190 392M301 357L323 350');
  v.vidro('ma1', 'M148 241Q101 220 151 174Q201 137 250 192Q278 224 232 238L248 282Q210 326 134 302Z');
  v.vidro('pe2', 'M156 206Q164 185 184 201L225 202Q237 229 219 254Q191 233 164 247Z');
  v.tinta('M169 217L189 222M204 224L220 221M196 220L190 239L200 240M176 259L213 263M174 274L169 290M207 269L213 299M144 208Q127 193 178 176');
  v.vidro('ma1', 'M135 394L220 399L245 379L311 383L274 445L130 457Z');
  v.vidro('ou3', 'M152 388Q202 374 220 395Q244 368 311 383L276 397L216 405Z');
  v.vidro('br2', 'M95 330Q126 325 179 371Q121 350 95 330Z');
  v.vidro('pe2', 'M115 425Q135 346 184 362L195 376L168 371L152 406Z', 'M198 415Q226 370 286 387L305 403L270 420Z');
  v.tinta('M143 373L172 380M149 384L163 390M215 416Q233 396 266 397M231 422L271 407');
}

function joao(v) {
  v.vidro('ru2', 'M32 322Q50 242 162 269L269 303L271 407L170 459L61 414Z');
  v.vidro('ve1', 'M215 266Q295 300 302 376L252 393Z');
  v.tinta('M57 323L175 373M107 279L116 331M158 445L188 387M206 294L217 363');
  v.vidro('ma1', 'M92 267Q125 242 136 203Q154 147 208 170Q254 186 242 242L254 304L202 289Z');
  v.vidro('pe2', 'M145 248Q143 223 159 192Q192 206 212 195L216 228Q212 259 194 270L218 299L130 272Q155 269 145 248Z');
  v.tinta('M153 215L167 218M180 218L200 219M184 224H193M168 221L162 238L175 239M163 247L182 249M134 230L119 258M220 195Q247 211 230 253');
  v.vidro('ma1', 'M179 432L267 363L335 368L254 447Z');
  v.vidro('ou3', 'M189 430L272 356L315 365L275 372L189 443Z');
  v.vidro('br2', 'M135 337Q183 329 224 354L163 349Z');
  v.vidro('pe2', 'M175 403Q188 339 245 348L260 360L227 382Z', 'M291 365L306 347L331 361L320 394Z');
  v.tinta('M202 365L231 355M214 371L232 365M299 365L318 379');
}

// Limites do aro em cada fotografia de 960 px, da esquerda para a direita.
export const evangelistas = {
  mateus: { foto: mateusMarcos, aro: [44, 111, 380, 320], desenhar: mateus },
  marcos: { foto: mateusMarcos, aro: [540, 111, 380, 320], desenhar: marcos },
  lucas: { foto: lucasJoao, aro: [42, 138, 380, 344], desenhar: lucas },
  joao: { foto: lucasJoao, aro: [540, 138, 380, 344], desenhar: joao },
};

export function retrato(id) {
  const { foto, aro, desenhar } = evangelistas[id];
  const v = new Vitral(580, 32);
  v.larg = 380;
  florao(v, 0);
  florao(v, 180);
  v.vidro('ou2', circ(190, 290, 188)).vidro('ce2', circ(190, 290, 160));
  v.tinta('M33 270L71 276L101 258M71 276L93 315M347 268L318 278L276 254M318 278L298 316');
  v.vidro('ou3', circ(190, 208, 94)).contorno(circ(190, 208, 83));
  v.recorte(circ(190, 290, 160), () => desenhar(v));

  // Na foto tomada de baixo, o aro circular aparece como elipse. Projetamos
  // só essa região no círculo do desenho. O conjunto escala como uma peça.
  const disco = `<clipPath id="aro-${id}"><circle cx="190" cy="290" r="190"/></clipPath>
    <g clip-path="url(#aro-${id})">
      <svg y="100" width="380" height="380" viewBox="${aro.join(' ')}" preserveAspectRatio="none">
        <image class="foto" data-src="${foto}"/>
      </svg>
    </g>`;
  return { larg: v.larg, alt: v.alt, svg: v.svg + disco };
}
