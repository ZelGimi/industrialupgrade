export default {
  title: 'Industrial Upgrade',
  url: 'https://zelgimi.github.io',
  baseUrl: '/industrialupgrade/',
  onBrokenLinks: 'warn',
  onBrokenMarkdownLinks: 'warn',
  presets: [['classic', {
    docs: { sidebarPath: './sidebars.ts', editUrl: 'https://github.com/ZelGimi/industrialupgrade/tree/wiki/' },
    blog: false,
    theme: { customCss: './src/css/custom.css' },
  }]],
  themeConfig: {
    colorMode: { defaultMode: 'dark', disableSwitch: true },
    navbar: {title: 'Industrial Upgrade', items: [
      {to: '/docs/', label: 'Документація', position: 'left'},
      {href: 'https://zelgimi.github.io/industrialupgrade/catalog/', label: 'Каталог і квести', target: '_blank', position: 'left'},
      {href: 'https://github.com/ZelGimi/industrialupgrade', label: 'GitHub', position: 'right'},
    ]},
  },
};
