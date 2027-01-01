'use strict';
const view = document.querySelector('#view');
const query = document.querySelector('#query');
const sections = {home:'Огляд',items:'Предмети',blocks:'Блоки',crafts:'Крафти',quests:'Квести',addons:'Аддони',guides:'Пояснення'};
let catalog, lookup, page = 1, scope = '', request = 0;
const localTextures = new Map();
const questGroups = {
  main: 'Початок', primal: 'Первісна епоха', steamTab: 'Паровий етап',
  baseElectricTab: 'Базова електрика', improvedElectricTab: 'Покращена електрика',
  advancedElectricTab: 'Просунута електрика', perElectricTab: 'Досконала електрика',
};
let questGroup = 'main';
let questDisplay = 'map';

function el(tag, text, cls) {
  const node = document.createElement(tag);
  if (text !== undefined) node.textContent = text;
  if (cls) node.className = cls;
  return node;
}
function link(text, href) {
  const node = el('a', text);
  node.href = href;
  return node;
}
const route = (section, id) => '#' + section + '/' + encodeURIComponent(id);
const staticCatalog = document.documentElement.hasAttribute('data-static');
const asset = path => (staticCatalog ? './texture/' : '/texture/') + path.split('/').map(encodeURIComponent).join('/');
const recipeUrl = id => staticCatalog
  ? './recipes/' + btoa(id).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '') + '.json'
  : '/api/recipes/' + encodeURIComponent(id);
function icon(entry, large=false) {
  const url = localTextures.get(entry.id) || (entry.image && asset(entry.image));
  if (!url) return document.createDocumentFragment();
  const img = el('img', undefined, 'icon' + (large ? ' large' : ''));
  img.src = url;
  img.alt = '';
  img.loading = 'lazy';
  return img;
}
function card(item, section) {
  const node = el('article', undefined, 'card');
  node.append(icon(item),link(item.name, route(section,item.id)),el('p',item.description?.[0] && Array.isArray(item.description) ? item.description[0] : item.id,'muted'));
  return node;
}
function list(records, section, draw = card) {
  if (!records.length) {
    view.append(el('p','За цими умовами записів немає.','muted'));
    return;
  }
  const grid = el('div',undefined,'grid');
  for (const record of records.slice(0, page * 48)) grid.append(draw(record,section));
  view.append(grid);
  if (records.length > page * 48) {
    const more = el('button','Показати ще');
    more.onclick = () => { page++; render(); };
    view.append(more);
  }
}
function ingredient(value) {
  if (!value) return el('span','');
  if (Array.isArray(value)) {
    const group = el('span');
    value.forEach((part,i) => { if(i) group.append(' / '); group.append(ingredient(part)); });
    return group;
  }
  const id = typeof value === 'string' ? value : value.type === 'tag' ? '#' + value.id :
    value.item || value.items || value.id || (value.tag && '#' + value.tag);
  if (Array.isArray(id)) return ingredient(id);
  if (typeof id !== 'string') return el('span','Спеціальний інгредієнт');
  const entry = lookup.get(id);
  const count = typeof value === 'object' ? value.count || value.amount || 1 : 1;
  const text = (entry?.name || id) + (count > 1 ? ' ×' + count : '');
  const node = entry ? link(text,route('entry',id)) : el('span',text);
  const fluid = typeof value === 'object' && (value.contained_fluid || value.components?.['industrialupgrade:fluid'] ||
    (value.fluid && {id:value.fluid, amount:value.amount}));
  node.title = fluid ? text + ' · ' + fluid.id + ' · ' + fluid.amount + ' mB' : text;
  return node;
}
function craft(recipe) {
  const data = recipe.data;
  const box = el('details',undefined,'card recipe');
  box.open = true;
  box.append(el('summary',data.type || recipe.id),el('small', recipe.id));
  const body = el('div',undefined,'recipe-body');
  const input = data.inputs || data.ingredients || (data.ingredient ? [data.ingredient] : []);
  if (data.pattern && data.key) {
    const grid = el('div',undefined,'slots');
    for (const row of data.pattern) {
      for (const key of row.padEnd(3,' ')) {
        const value = data.key[key];
        const cell = el('div',undefined,'slot');
        const part = ingredient(value);
        const entry = lookup.get(typeof value === 'string' ? value : value?.item || value?.items || value?.id);
        if (entry?.image || localTextures.has(entry?.id)) part.replaceChildren(icon(entry));
        cell.append(part);
        grid.append(cell);
      }
    }
    body.append(grid);
    const legend = el('ul',undefined,'refs');
    for (const [key,value] of Object.entries(data.key)) {
      const li = el('li',key + ' · ');
      li.append(ingredient(value));
      legend.append(li);
    }
    body.append(legend);
  } else if (input.length) {
    body.append(el('strong','Вхід'));
    const ul = el('ul',undefined,'refs');
    for (const part of input) { const li = el('li'); li.append(ingredient(part)); ul.append(li); }
    body.append(ul);
  }
  const result = data.result ? [data.result] : data.outputs || [];
  if (result.length) {
    const line = el('p','Результат · ');
    result.forEach((part,i) => { if(i) line.append(', '); line.append(ingredient(part)); });
    body.append(line);
  }
  if (data['neoforge:conditions']) body.append(el('p','Умови завантаження є в JSON рецепта.','muted'));
  const raw = el('details');
  raw.append(el('summary','JSON рецепта'),el('pre',JSON.stringify(data,null,2)));
  body.append(raw);
  box.append(body);
  return box;
}
function textureControls(entry) {
  const row = el('div',undefined,'toolbar');
  if (entry.image) {
    const download = link('Завантажити оригінальну текстуру',asset(entry.image));
    download.download = entry.image.split('/').at(-1);
    row.append(download);
  }
  const label = el('label','Переглянути власну PNG-текстуру ');
  const file = el('input');
  file.type = 'file';
  file.accept = 'image/png';
  file.onchange = () => {
    if (file.files[0]?.type !== 'image/png') return;
    if (localTextures.has(entry.id)) URL.revokeObjectURL(localTextures.get(entry.id));
    localTextures.set(entry.id, URL.createObjectURL(file.files[0]));
    render();
  };
  label.append(file);
  row.append(label);
  if (localTextures.has(entry.id)) {
    const clear = el('button','Скинути перегляд');
    clear.onclick = () => { URL.revokeObjectURL(localTextures.get(entry.id)); localTextures.delete(entry.id); render(); };
    row.append(clear);
  }
  return row;
}
function matches(x, term) {
  return [x.id,x.name,x.group,...[x.description].flat()].some(v => String(v || '').toLocaleLowerCase().includes(term));
}
function current() {
  const [section, ...rest] = (location.hash.slice(1) || 'home').split('/');
  try { return [section,decodeURIComponent(rest.join('/'))]; }
  catch { return ['home','']; }
}
function previousQuest(quest, key) {
  return catalog.quests.find(candidate => candidate.group === quest.group && candidate.key === key)
    || catalog.quests.find(candidate => candidate.key === key);
}
function questMap(quests) {
  const viewport = el('div', undefined, 'quest-viewport');
  viewport.tabIndex = 0;
  viewport.setAttribute('aria-label', 'Карта квестів. Прокручуйте, щоб переглянути всю карту.');
  const map = el('div', undefined, 'quest-map');
  const tooltip = el('div', undefined, 'quest-tooltip');
  tooltip.id = 'quest-tooltip';
  tooltip.setAttribute('role', 'tooltip');
  tooltip.hidden = true;
  const margin = 55, scale = 1.65;
  const positions = quests.map(q => q.position);
  const minX = Math.min(...positions.map(p => p[0]));
  const minY = Math.min(...positions.map(p => p[1]));
  const width = Math.ceil((Math.max(...positions.map(p => p[0])) - minX) * scale + margin * 2);
  const height = Math.ceil((Math.max(...positions.map(p => p[1])) - minY) * scale + margin * 2);
  map.style.width = width + 'px';
  map.style.height = height + 'px';
  const coordinates = new Map(quests.map(q => [q.id, [
    (q.position[0] - minX) * scale + margin, (q.position[1] - minY) * scale + margin,
  ]]));
  const connections = el('canvas', undefined, 'quest-edges');
  connections.width = width;
  connections.height = height;
  connections.setAttribute('aria-hidden', 'true');
  map.append(connections);
  const ctx = connections.getContext('2d');
  if (ctx) {
    ctx.strokeStyle = '#638981';
    ctx.lineWidth = 2;
    for (const q of quests) {
      for (const key of q.prev) {
        const from = coordinates.get(previousQuest(q,key)?.id);
        if (!from) continue;
        const to = coordinates.get(q.id);
        const mid = (from[0] + to[0]) / 2;
        ctx.beginPath();
        ctx.moveTo(...from);
        ctx.lineTo(mid,from[1]);
        ctx.lineTo(mid,to[1]);
        ctx.lineTo(...to);
        ctx.stroke();
      }
    }
  }

  let active = null;
  function show(node, quest) {
    active?.removeAttribute('aria-describedby');
    active = node;
    tooltip.replaceChildren(el('strong',quest.name),
      el('p',quest.description || 'Опису в ігровій локалізації немає.'),
      el('small','Відкрити квест, щоб прочитати повний опис'));
    node.setAttribute('aria-describedby',tooltip.id);
    tooltip.hidden = false;
    const rect = node.getBoundingClientRect();
    const gap = 12;
    const left = rect.right + tooltip.offsetWidth + gap <= window.innerWidth
      ? rect.right + gap : Math.max(gap, rect.left - tooltip.offsetWidth - gap);
    tooltip.style.left = left + 'px';
    tooltip.style.top = Math.max(gap, Math.min(rect.top, window.innerHeight - tooltip.offsetHeight - gap)) + 'px';
  }
  function hide() {
    active?.removeAttribute('aria-describedby');
    active = null;
    tooltip.hidden = true;
  }
  for (const q of quests) {
    const node = link('',route('quest',q.id));
    node.className = 'quest-node' + (q.prev.length ? '' : ' quest-node-start');
    node.setAttribute('aria-label',q.name);
    const [x,y] = coordinates.get(q.id);
    node.style.left = x + 'px';
    node.style.top = y + 'px';
    node.append(el('span',q.name.slice(0,1).toLocaleUpperCase(),'quest-node-icon'),
      el('span',q.name,'quest-node-label'));
    node.addEventListener('pointerenter',event => { if (event.pointerType !== 'touch') show(node,q); });
    node.addEventListener('pointerleave',() => { if (document.activeElement !== node) hide(); });
    node.addEventListener('focus',() => show(node,q));
    node.addEventListener('blur',hide);
    node.addEventListener('keydown',event => { if (event.key === 'Escape') hide(); });
    map.append(node);
  }
  viewport.addEventListener('scroll',hide,{passive:true});
  viewport.append(map);
  return [viewport,tooltip];
}
async function render() {
  if (!catalog) return;
  const serial = ++request;
  const [section,id] = current();
  for (const a of document.querySelectorAll('nav a')) {
    if (a.hash === '#' + section) a.setAttribute('aria-current','page');
    else a.removeAttribute('aria-current');
  }
  view.replaceChildren();
  const term = query.value.trim().toLocaleLowerCase();
  if (term) {
    view.append(el('h1','Результати пошуку'));
    const entries = catalog.entries.filter(x => matches(x,term));
    const quests = catalog.quests.filter(x => matches(x,term));
    const others = [...catalog.addons.map(x => ({...x,section:'addon'})), ...catalog.guides.map(x => ({...x,section:'guide'}))].filter(x => matches(x,term));
    list([...entries.map(x => ({...x,section:'entry'})),...quests.map(x => ({...x,section:'quest'})),...others],
      '', x => card(x,x.section));
  } else if (section === 'home') {
    const hero = el('div',undefined,'hero');
    hero.append(el('h1','Industrial Upgrade'),el('p','Ігровий довідник. Знайдіть предмет чи блок, перевірте крафт і відкрийте квест із книги мода.'),
      link('Переглянути квести','#quests'));
    view.append(hero);
    list([
      {id:'items',name:'Предмети й блоки',description:[catalog.entries.length + ' записів']},
      {id:'crafts',name:'Крафти й машинні рецепти',description:[catalog.recipeCount + ' визначень']},
      {id:'addons',name:'Аддони',description:[catalog.addons.length + ' аддонів']}
    ],'', x => { const c = card(x,''); c.querySelector('a').href='#'+x.id; return c; });
  } else if (['items','blocks','crafts'].includes(section)) {
    view.append(el('h1',sections[section]));
    const filter = el('select');
    filter.setAttribute('aria-label','Джерело');
    filter.append(new Option('Усі моди',''),new Option('Industrial Upgrade','industrialupgrade'));
    for (const addon of catalog.addons) filter.append(new Option(addon.name,addon.id));
    filter.value = scope;
    filter.onchange = () => { scope=filter.value; page=1; render(); };
    view.append(filter);
    if (section === 'crafts') {
      list(catalog.recipeItems.filter(id => !scope || id.startsWith(scope+':')).map(id => lookup.get(id) || {id,name:id}),'entry');
    } else list(catalog.entries.filter(x => x.kinds.includes(section === 'items' ? 'item' : 'block') && (!scope || x.id.startsWith(scope+':'))),'entry');
  } else if (section === 'entry') {
    const entry = lookup.get(id) || {id,name:id,description:[],kinds:[]};
    view.append(el('h1',entry.name),el('p',entry.id,'muted'),icon(entry,true),textureControls(entry));
    for (const description of entry.description) view.append(el('p',description));
    if (!entry.description.length) view.append(el('p', 'Дивіться джерела отримання нижче. Окремого опису для цього запису в індексованій локалізації немає.','muted'));
    view.append(el('h2','Рецепти отримання'));
    try {
      if (!catalog.recipeItems.includes(id)) {
        view.append(el('p','У ресурсах цієї версії рецепта отримання немає.','muted'));
        return;
      }
      const result = await fetch(recipeUrl(id));
      if (!result.ok) throw new Error('recipe request');
      const recipes = await result.json();
      if (serial !== request) return;
      if (!recipes.length) view.append(el('p','У ресурсах цієї версії рецепта отримання немає.','muted'));
      else view.append(...recipes.map(craft));
    } catch { if (serial === request) view.append(el('p','Не вдалося завантажити рецепти.','error')); }
  } else if (section === 'quests') {
    view.append(el('h1','Квести'));
    const groups = [...new Set(catalog.quests.map(x=>x.group))];
    if (!groups.includes(questGroup)) questGroup = groups[0];
    const picker = el('select');
    picker.setAttribute('aria-label','Етап книги квестів');
    picker.append(...groups.map(g=>new Option(questGroups[g] || g,g)));
    picker.value = questGroup;
    picker.onchange = () => { questGroup=picker.value; page=1; render(); };
    const toolbar = el('div',undefined,'toolbar quest-toolbar');
    toolbar.append(picker);
    for (const [mode, caption] of [['map','Карта'],['list','Список']]) {
      const button = el('button',caption);
      button.setAttribute('aria-pressed',String(questDisplay === mode));
      button.onclick = () => { questDisplay=mode; page=1; render(); };
      toolbar.append(button);
    }
    view.append(toolbar);
    const quests = catalog.quests.filter(q => q.group === questGroup);
    if (questDisplay === 'map') view.append(...questMap(quests));
    else list(quests,'quest');
  } else if (section === 'quest') {
    const q = catalog.quests.find(x=>x.id===id);
    if (!q) return view.append(el('h1','Квест не знайдено'));
    view.append(el('h1',q.name),el('p',questGroups[q.group] || q.group,'muted'),el('p',q.description || 'Окремий текст квесту в локалізації відсутній.','prose'));
    if (q.requirements.length) {
      const requirements = el('details');
      const ul = el('ul',undefined,'refs');
      for (const text of q.requirements) ul.append(el('li',text));
      requirements.append(el('summary','Вимоги з вихідного коду'),ul);
      view.append(requirements);
    }
    if (q.prev.length) {
      view.append(el('h2','Попередні квести'));
      for (const prerequisite of q.prev) {
        const prev = previousQuest(q,prerequisite);
        view.append(prev ? link(prev.name,route('quest',prev.id)) : el('p',prerequisite),' ');
      }
    }
  } else if (section === 'addons' || section === 'guides') {
    view.append(el('h1',sections[section]));
    list(section === 'addons' ? catalog.addons : catalog.guides,section === 'addons' ? 'addon' : 'guide');
  } else if (section === 'addon') {
    const a = catalog.addons.find(x=>x.id===id);
    if (!a) return view.append(el('h1','Аддон не знайдено'));
    view.append(el('h1',a.name),el('p',a.id+' · '+a.version,'muted'),el('p',a.description || 'Опис відсутній у метаданих JAR.'));
    if(a.dependencies.length) {
      view.append(el('h2','Залежності'));
      for(const dep of a.dependencies) view.append(el('p',dep.modId+' '+(dep.versionRange || '')));
    }
    list(catalog.entries.filter(x=>x.id.startsWith(a.id+':')),'entry');
  } else if (section === 'guide') {
    const g = catalog.guides.find(x=>x.id===id);
    if (!g) return view.append(el('h1','Сторінку не знайдено'));
    const content = g.description.replace(/^---\n[\s\S]*?\n---\n/,'');
    for (const block of content.trim().split(/\n\s*\n/)) {
      if (/^#{1,5} /.test(block) && !block.includes('\n')) {
        const h = block.match(/^(#+) (.+)/);
        view.append(el('h'+h[1].length,h[2]));
      } else view.append(el(block.startsWith('```') ? 'pre' : 'p',block,'prose'));
    }
  } else view.append(el('h1','Сторінку не знайдено'),link('До огляду','#home'));
}

window.addEventListener('hashchange',()=>{query.value='';scope='';page=1;render();window.scrollTo(0,0);});
query.addEventListener('input',()=>{page=1;render();});
document.querySelector('#search').addEventListener('submit',event=>event.preventDefault());
fetch(staticCatalog ? './catalog.json' : '/api/catalog').then(response=>{
  if (!response.ok) throw new Error('catalog request');
  return response.json();
}).then(data=>{
  catalog=data;
  lookup=new Map(data.entries.map(x=>[x.id,x]));
  document.querySelector('#version').textContent='Minecraft '+data.version+' · '+data.revision;
  render();
}).catch(()=>view.replaceChildren(el('p','Не вдалося прочитати каталог.','error')));
