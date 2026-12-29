// Helper bersama untuk modul *-reference.mjs.
export const id = n => '00000000-0000-4000-8000-' + String(n).padStart(12, '0');

export const page = (item, limit = 20) => ({items: [item], total: 1, offset: 0, limit});

export function allowNull(schemas, fieldsBySchema) {
  for (const [name, fields] of Object.entries(fieldsBySchema)) {
    for (const field of fields) {
      const property = schemas[name]?.properties?.[field];
      if (!property) throw Error('Missing nullable field ' + name + '.' + field);
      if (property.anyOf?.some(option => option.type === 'null')) continue;
      schemas[name].properties[field] = {anyOf: [property, {type: 'null'}]};
    }
  }
}
