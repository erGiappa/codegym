// Descrizione dei quattro livelli del catalogo. `base` coincide con il percorso API e con la rotta frontend.
// `newLabel` è la voce del pulsante di creazione: l'articolo segue il genere del nome (materia, modulo, argomento, lezione).
export const KINDS = {
  subject: { label: 'Materia', newLabel: 'Nuova materia', plural: 'Materie', base: '/subjects', child: 'module', childPath: 'modules' },
  module: { label: 'Modulo', newLabel: 'Nuovo modulo', plural: 'Moduli', base: '/modules', child: 'topic', childPath: 'topics' },
  topic: { label: 'Argomento', newLabel: 'Nuovo argomento', plural: 'Argomenti', base: '/topics', child: 'lesson', childPath: 'lessons' },
  lesson: { label: 'Lezione', newLabel: 'Nuova lezione', plural: 'Lezioni', base: '/lessons' },
};

export const itemPath = (kind, id) => `${KINDS[kind].base}/${id}`;
