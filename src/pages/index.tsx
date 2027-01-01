import React from 'react';
import Layout from '@theme/Layout';
import Link from '@docusaurus/Link';
export default function Home() {
  return <Layout title="Вікі"><main className="wiki-home">
    <h1>Industrial Upgrade</h1>
    <p>Довідник механізмів, крафтів та квестів і документація для авторів збірок.</p>
    <Link className="button button--primary" to="/catalog/">Відкрити каталог</Link>
    <Link className="button button--secondary" to="/docs/">Читати документацію</Link>
  </main></Layout>;
}
