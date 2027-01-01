import React from 'react';
import Layout from '@theme/Layout';
import Link from '@docusaurus/Link';
export default function Home() {
  return <Layout title="Вікі"><main className="wiki-home">
    <h1>Industrial Upgrade</h1>
    <p>Довідник механізмів, крафтів та квестів і документація для авторів збірок.</p>
    <a className="button button--primary" href="/industrialupgrade/catalog/" target="_blank" rel="noopener noreferrer">Відкрити каталог</a>
    <Link className="button button--secondary" to="/docs/">Читати документацію</Link>
  </main></Layout>;
}
