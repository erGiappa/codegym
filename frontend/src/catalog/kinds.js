// Descrizione dei quattro livelli del catalogo. `base` coincide con il percorso API e con la rotta frontend.
export const KINDS = {
  subject: { label: 'Materia', plural: 'Materie', base: '/subjects', child: 'module', childPath: 'modules' },
  module: { label: 'Modulo', plural: 'Moduli', base: '/modules', child: 'topic', childPath: 'topics' },
  topic: { label: 'Argomento', plural: 'Argomenti', base: '/topics', child: 'lesson', childPath: 'lessons' },
  lesson: { label: 'Lezione', plural: 'Lezioni', base: '/lessons' },
};

export const itemPath = (kind, id) => `${KINDS[kind].base}/${id}`;
