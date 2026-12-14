/* ==============================================================================
   GRAFSIS v1.005 - Central de Ajuda, Tutorial Interativo & Manual do Usuário PDF
   Acessível pelo Menu do Usuário (topo direito, abaixo de Modo Dia/Noite) ou F1
   ============================================================================== */

window.grafsisHelp = {
  PDF_PATH: 'docs/Manual_Usuario_GRAFSIS_v1.005.pdf',
  HTML_MANUAL_PATH: 'docs/manual-usuario.html',
  APK_DOWNLOAD_URL: 'https://github.com/tinhosys/grafsis/releases/download/app-latest/GRAFSIS-Mobile.apk',
  activeTab: 'inicio',
  searchQuery: '',
  tourIndex: 0,
  tourActive: false,

  screensGuide: [
    {
      id: 'login',
      icon: '🔐',
      title: '1. Acesso e Login (CPF + Senha)',
      badge: 'Acesso',
      summary: 'Entrada rápida por CPF com máscara automática e senha numérica de 4 dígitos.',
      bullets: [
        'Digite seu CPF (ou login) e a senha de 4 dígitos. Usuários novos usam a senha temporária 0000 (válida por até 10 acessos até definir a senha pessoal).',
        'A opção "Lembrar-me" mantém seu CPF preenchido para os próximos acessos.',
        'A empresa/gráfica vinculada ao seu operador é ativada automaticamente após o login.',
        'Clique na logomarca da gráfica no topo esquerdo (perfil Proprietário) para abrir o Painel Exclusivo do Proprietário.'
      ]
    },
    {
      id: 'dashboard',
      icon: '📊',
      title: '2. Dashboard (Visão Geral)',
      badge: 'Painel',
      summary: 'Resumo gerencial em tempo real da operação da gráfica.',
      bullets: [
        'Exibe totalizadores de pedidos, andamento da produção, clientes ativos e indicadores financeiros (conforme seu perfil).',
        'Permite acessar rapidamente novos pedidos, pendências e módulos principais.',
        'O cabeçalho superior reúne atalhos fixos: + Novo Pedido, Dashboard, Clientes, Pedidos, Mural, Catálogo, Calc. m², 3D, Relatórios, Dia/Noite e Notificações.'
      ]
    },
    {
      id: 'pedidos',
      icon: '🧾',
      title: '3. Operação / Pedidos & Novo Pedido',
      badge: 'Comercial',
      summary: 'Coração comercial do GRAFSIS: orçamentos, pré-vendas, vendas, caixa, O.S. e entrega.',
      bullets: [
        'Filtre pedidos por Cliente, Produto, Fase (1 a 8), Saldo Financeiro (Devedor/Pago) e Período de Datas.',
        'Tipos de operação: Orçamento, Pré-Venda, Venda, Patrocínio e Permuta. O código #ID oficial é atribuído assim que o cliente é selecionado.',
        'Adicione itens com cálculo automático por m² (largura × altura), metro linear, unidade ou Impressão 3D integrada.',
        'Botão Registrar Operação (amarelo → verde "Operação Registrada") trava itens e valores contra alterações acidentais. Gerentes/Proprietários possuem Chave ON/OFF para edição pós-registro.',
        'Mesmo após o registro, permanecem livres: Prazo de Entrega, Observações Técnicas, Valor de Entrada, Botão Caixa, Repositório de Fotos/Google Drive e Checkboxes de liberação para O.S.',
        'Botão Caixa: parcelamento inteligente em até 6x, taxa de juros mensal (0,0% a 9,9% a.m. Tabela Price), vencimento da 1ª parcela, baixa de parcelas e cobrança via Mercado Pago (Pix / Cartão).'
      ]
    },
    {
      id: 'mural',
      icon: '🏭',
      title: '4. Mural de Serviços (Kanban de Produção)',
      badge: 'Produção',
      summary: 'Esteira visual das 8 fases industriais com arrastar e soltar (Drag & Drop).',
      bullets: [
        '8 Fases oficiais: 1. Orçamento → 2. Pré-Venda → 3. Aprovação → 4. Liberação (O.S.) → 5. Produção → 6. Acabamento → 7. Expedição (Embalagem) → 8. Entrega.',
        'Use os filtros semanais "Pedidos da Semana" e "Semana que Vem", além da busca por cliente/código, para organizar a fila da oficina.',
        'Arraste cards entre colunas no computador ou use os botões de avanço/recuo e visualização sanfona no celular.',
        'Cada card oferece atalho direto para "📋 Abrir O.S." (sem valores financeiros) ou "📦 Emitir Protocolo de Entrega" quando entregue.'
      ]
    },
    {
      id: 'portal',
      icon: '✅',
      title: '5. Portal de Aprovação Online & WhatsApp',
      badge: 'Cliente',
      summary: 'Aprovação digital sem senha pelo cliente com PIN de 4 dígitos e carimbo GPS.',
      bullets: [
        '4 modalidades de envio pelo WhatsApp: (1) Link Técnico sem valores, (2) Link Completo com valores, (3) Senha PIN de 4 dígitos e (4) Recibo Digital.',
        'O cliente abre o link direto no celular (sem precisar de login), confere artes, medidas e valores, informa o telefone e o PIN de 4 dígitos.',
        'Ao aprovar, o GRAFSIS grava data/hora com segundos, modelo do dispositivo e geolocalização (GPS), exibe a Tarja Verde de Aceite e dispara notificação no sino do topo.'
      ]
    },
    {
      id: 'clientes',
      icon: '👥',
      title: '6. Clientes',
      badge: 'Cadastro',
      summary: 'Cadastro unificado PF/PJ com ViaCEP, Plus Code e até 3 telefones.',
      bullets: [
        'Busca instantânea por nome/documento e navegação alfabética (A-Z).',
        'Validação de CPF/CNPJ, preenchimento automático de endereço pelo CEP (ViaCEP) e suporte a Plus Code (Google Maps).',
        'Limite canônico de 3 telefones: 1 Principal (protegido pela Regra de Ouro contra alteração acidental) + 2 telefones Standby com nome do contato.',
        'Atalho direto no card do cliente para abrir conversa no WhatsApp ou iniciar um Novo Pedido.'
      ]
    },
    {
      id: 'catalogo',
      icon: '📦',
      title: '7. Catálogo de Produtos & Fornecedores',
      badge: 'Estoque',
      summary: 'Produtos precificados por m², linear ou unidade e gestão de fornecedores.',
      bullets: [
        'Cadastre produtos com foto, categoria, unidade de medida (m², linear, unidade ou unidades personalizadas) e preço base.',
        'Cada produto do catálogo possui atalho direto para simulação na Calculadora m².',
        'Em Fornecedores / Grupos, gerencie fornecedores de insumos (lonas, vinil, chapas, tintas, brindes) com histórico de negociações e lançamento rápido de conta a pagar.'
      ]
    },
    {
      id: 'calculadoras',
      icon: '🧮',
      title: '8. Calculadora m² e Calculadora 3D',
      badge: 'Ferramentas',
      summary: 'Orçamentos rápidos de comunicação visual e impressão 3D com emissão oficial.',
      bullets: [
        'Calculadora m²: selecione o produto, informe largura, altura, quantidade e desconto para obter área total e preço na hora.',
        'Calculadora 3D: calcula peças por material (PLA, PETG, ABS, TPU/PTU, PLA Silk, Resina), gramas, tempo (horas/minutos), qualidade da camada, cores (AMS/purga) e markup configurável.',
        'Na Calculadora 3D (v1.004+): faça upload da imagem de layout 3D, aplique valor com desconto (bloqueio automático acima de 50%), copie orçamento para WhatsApp ou gere o Pedido Oficial + PDF A4 + O.S. 1 A4 + Protocolo de Entrega.'
      ]
    },
    {
      id: 'relatorios',
      icon: '🖨️',
      title: '9. Central de Relatórios Gerenciais A4',
      badge: 'Relatórios',
      summary: '5 relatórios profissionais prontos para impressão ou salvar em PDF.',
      bullets: [
        'O.S. 1 Folha A4 por Item (Sem Valores): individual por pedido ou em lote para toda a produção ativa, com cubagem m², prazo, autorizador e checklist de produção.',
        'Mapa de Produção por Prazo: fila cronológica de entregas e prioridades.',
        'Consumo de Materiais (m² & Filamento 3D): consolidado técnico de insumos.',
        'Desempenho por Operador / Conversão: métricas comerciais por vendedor.',
        'Romaneio de Expedição: listagem de conferência para entrega e despacho.'
      ]
    },
    {
      id: 'financeiro',
      icon: '💰',
      title: '10. Financeiro (Contas a Pagar e Receber)',
      badge: 'Financeiro',
      summary: 'Controle de entradas, saídas, saldo previsto e baixa de lançamentos.',
      bullets: [
        'Cards de resumo no topo: Total a Receber, Total a Pagar e Saldo Previsto.',
        'Filtre lançamentos por período (Data Início e Data Fim) e por tipo (Todos, A Receber, A Pagar).',
        'Crie contas manualmente (+ Nova Conta a Pagar / Receber) ou acompanhe lançamentos gerados pelos pedidos.',
        'Use "Dar Baixa" para quitar títulos. A exclusão de registros é restrita a Gerente, Proprietário e Admin.'
      ]
    },
    {
      id: 'config',
      icon: '⚙️',
      title: '11. Configurações, Auditoria, Perfil e Nuvem',
      badge: 'Admin',
      summary: 'Governança, segurança, nuvem 100% online e personalização.',
      bullets: [
        'Meu Perfil e Senha: troque sua senha pessoal de 4 dígitos e foto de avatar.',
        'Configurações / Admin: dados da gráfica (logo, CNPJ, endereço), gestão de usuários, conexão Supabase Cloud e credenciais do Mercado Pago.',
        'Livro de Ocorrências (Auditoria): registro imutável de reaberturas e alterações em pedidos finalizados (exclusivo Proprietário e Admin).',
        'Status 100% CONECTADO (menu lateral) monitora a nuvem Supabase em tempo real; rodapé inferior exibe o Monitor de Notícias e relógio ao vivo.'
      ]
    }
  ],

  workflows: [
    {
      title: 'Como criar um pedido e enviar para aprovação do cliente',
      tag: 'Mais usado',
      steps: [
        'Clique no botão azul "+ NOVO PEDIDO" no cabeçalho superior.',
        'Selecione o Cliente (o número #ID oficial é gerado automaticamente).',
        'Escolha o Tipo de Operação (Orçamento, Pré-Venda ou Venda) e adicione os itens (m², linear, unidade ou 3D).',
        'Anexe fotos/artes no Repositório da Operação (ou vincule pasta do Google Drive) e defina o Prazo de Entrega.',
        'Clique em "Registrar Operação" para oficializar o pedido.',
        'Na área de Link de Aprovação, clique em "Enviar WhatsApp" e escolha Link Técnico (sem valores) ou Link Completo (com valores) + Senha PIN de 4 dígitos.'
      ]
    },
    {
      title: 'Como liberar e imprimir a Ordem de Serviço (O.S. sem valores)',
      tag: 'Produção',
      steps: [
        'Abra o pedido já registrado como Venda, Patrocínio ou Permuta.',
        'Verifique se os checkboxes de liberação dos itens desejados estão marcados.',
        'Clique em "Emitir O.S." no formulário ou acesse "Relatórios" → "O.S. 1 Folha A4 por Item".',
        'A O.S. é aberta pronta para impressão sem nenhum valor financeiro, com medidas, cubagem m², layout, prazo e checklist de oficina.'
      ]
    },
    {
      title: 'Como receber pagamento, parcelar no Caixa ou cobrar via Pix/Cartão',
      tag: 'Financeiro',
      steps: [
        'Dentro do pedido, informe o Valor de Entrada (se houver) ou clique no botão "Caixa".',
        'Defina o número de parcelas (1x a 6x), a taxa de juros mensal (0,0% a 9,9%) e a data da 1ª parcela.',
        'Clique no status da parcela (Pendente / Pago) na grade analítica para dar baixa conforme os recebimentos.',
        'Se o Mercado Pago estiver configurado, gere o QR Code Pix ou Link de Cartão diretamente pelo Caixa e emita o Recibo Digital.'
      ]
    },
    {
      title: 'Como orçar e gerar um Pedido de Impressão 3D',
      tag: 'Impressão 3D',
      steps: [
        'Clique no botão "🧊 3D" no cabeçalho superior.',
        'Escolha o material (PLA, PETG, ABS, TPU, PLA Silk ou Resina), informe gramas, horas/minutos, qualidade e número de cores.',
        'Anexe a imagem do layout 3D, selecione o cliente, prazo e condições.',
        'Se desejar conceder desconto, digite o Valor Final desejado (o sistema valida o limite máximo de 50%).',
        'Clique em gerar pedido: o GRAFSIS cria o pedido oficial, abre o PDF A4 completo, libera O.S. / Protocolo e limpa o formulário para um novo registro.'
      ]
    },
    {
      title: 'Como acompanhar prazos no Mural de Serviços e emitir Protocolo de Entrega',
      tag: 'Expedição',
      steps: [
        'Acesse "Mural" no topo ou "Mural de serviços" no menu lateral.',
        'Use os filtros "Pedidos da Semana" e "Semana que Vem" para priorizar entregas.',
        'Arraste o card entre as fases (Liberação → Produção → Acabamento → Expedição → Entrega).',
        'Ao chegar na fase "Entrega", clique em "📦 Emitir Protocolo de Entrega" para imprimir o comprovante com campo de assinatura e documento do recebedor.'
      ]
    }
  ],

  rolesMatrix: [
    { role: 'ADMIN', label: 'Admin do Sistema', badge: 'bg-red-100 text-red-700', access: 'Acesso total, multi-empresas, configurações Supabase, usuários, auditoria e exclusões.' },
    { role: 'PROPRIETARIO', label: 'Proprietário', badge: 'bg-indigo-100 text-indigo-800', access: 'Gestão completa da gráfica, Painel do Proprietário, usuários da empresa, financeiro, edição pós-registro e auditoria.' },
    { role: 'GERENTE', label: 'Gerente Geral', badge: 'bg-purple-100 text-purple-700', access: 'Dashboard, Mural, Pedidos, Catálogo, Clientes, Fornecedores, Financeiro, chave ON/OFF de edição pós-registro e exclusões.' },
    { role: 'VENDAS', label: 'Comercial & Vendas', badge: 'bg-blue-100 text-blue-700', access: 'Dashboard, Pedidos, Mural, Catálogo, Clientes e Calculadoras (sem visualizar custos internos, financeiro ou exclusões).' },
    { role: 'PRODUCAO', label: 'Operador de Produção', badge: 'bg-amber-100 text-amber-700', access: 'Dashboard e Mural de Serviços com O.S. técnica sem valores financeiros.' }
  ],

  faqs: [
    {
      q: 'Por que os campos do pedido ficam bloqueados após clicar em "Registrar Operação"?',
      a: 'Para proteger a integridade comercial e financeira. Após o registro, apenas Prazo de Entrega, Observações Técnicas, Valor de Entrada, Caixa, Repositório de Fotos/Drive e liberação de O.S. ficam abertos. Para alterar itens ou valores, um Gerente ou Proprietário deve acionar a Chave ON/OFF / Editar Operação (registrado no Livro de Ocorrências).'
    },
    {
      q: 'Por que não consigo emitir O.S. de um Orçamento ou Pré-Venda?',
      a: 'Por regra de produção, a Ordem de Serviço só é liberada para operações oficiais (Venda, Patrocínio ou Permuta) devidamente registradas. Converta o tipo da operação para Venda e registre o pedido.'
    },
    {
      q: 'O sistema funciona sem internet? O que significa "100% CONECTADO"?',
      a: 'O GRAFSIS opera 100% online sincronizado com a nuvem Supabase para garantir que todos os computadores e celulares vejam os mesmos dados em tempo real. O indicador verde "100% CONECTADO" no rodapé do menu lateral confirma a conexão ativa.'
    },
    {
      q: 'Qual o limite de telefones por cliente e por que o principal é protegido?',
      a: 'Cada cliente suporta até 3 telefones (1 Principal + 2 Standby com nome do contato). O telefone principal é protegido pela Regra de Ouro contra alterações acidentais na tela de vendas, pois também valida a aprovação digital via WhatsApp.'
    },
    {
      q: 'Como baixar ou imprimir o Manual Completo do Usuário em PDF?',
      a: 'Clique no botão verde "Baixar Manual Completo (PDF)" no topo desta Central de Ajuda. Você também pode abrir a versão web imprimível ou pressionar F1 a qualquer momento para reabrir esta ajuda.'
    }
  ],

  tourSteps: [
    {
      selector: '#header-company-brand',
      title: 'Logomarca & Painel do Proprietário',
      text: 'Identifica a gráfica ativa. Usuários com perfil Proprietário podem clicar aqui para abrir o Painel Exclusivo de Gestão.'
    },
    {
      selector: '#btn-header-new-order',
      title: 'Botão + Novo Pedido',
      text: 'Atalho principal do sistema: abre imediatamente o formulário para lançar um novo Orçamento, Pré-Venda ou Venda.'
    },
    {
      selector: 'header nav',
      title: 'Navegação Principal do Topo',
      text: 'Alterne rapidamente entre Dashboard, Clientes, Pedidos, Mural de Produção e Catálogo de Produtos.'
    },
    {
      selector: '#btn-header-calc',
      title: 'Calculadora de m²',
      text: 'Calcule instantaneamente área (largura × altura), quantidade, desconto e preço de produtos por metro quadrado.'
    },
    {
      selector: '#btn-header-calc3d',
      title: 'Calculadora de Impressão 3D',
      text: 'Precifique peças 3D (PLA, PETG, ABS, TPU, Resina) por gramas, tempo e cores, com upload de layout e geração oficial de Pedido + PDF + O.S.'
    },
    {
      selector: '#btn-header-reports',
      title: 'Central de Relatórios A4',
      text: 'Imprima O.S. 1 Folha A4 por item (individual ou em lote), Mapa de Produção, Consumo de Materiais, Desempenho e Romaneio.'
    },
    {
      selector: '#btn-theme-toggle',
      title: 'Modo Dia / Noite',
      text: 'Alterne entre o tema Claro (Dia) e Escuro (Noite) conforme sua preferência visual.'
    },
    {
      selector: '#btn-header-notification',
      title: 'Central de Notificações e Prazos',
      text: 'Acompanhe em tempo real as aprovações digitais enviadas pelos clientes pelo WhatsApp e alertas de prazos.'
    },
    {
      selector: '#main-sidebar',
      title: 'Menu Lateral Completo & Nuvem',
      text: 'Acesso a todos os módulos (incluindo Fornecedores, Financeiro, Portal de Aprovação e Configurações), status 100% CONECTADO e Suporte WhatsApp.'
    }
  ],

  init() {
    if (this._bound) return;
    this._bound = true;
    document.addEventListener('keydown', (e) => {
      if (e.key === 'F1') {
        e.preventDefault();
        if (window.authModule && typeof window.authModule.isAuthenticated === 'function' && !window.authModule.isAuthenticated()) {
          return;
        }
        this.openHelpModal();
      } else if (e.key === 'Escape') {
        if (this.tourActive) {
          this.stopTour();
        } else if (document.getElementById('grafsis-help-modal')) {
          this.closeHelpModal();
        }
      }
    });
  },

  esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  },

  openPdfManual() {
    window.open(this.PDF_PATH, '_blank', 'noopener');
  },

  openIosInstallGuide() {
    const old = document.getElementById('grafsis-ios-guide-modal');
    if (old) old.remove();
    const modal = document.createElement('div');
    modal.id = 'grafsis-ios-guide-modal';
    modal.className = 'fixed inset-0 z-[85] bg-slate-950/70 backdrop-blur-xs flex items-center justify-center p-4';
    modal.onclick = (e) => { if (e.target === modal) modal.remove(); };
    modal.innerHTML = `
      <div class="bg-white dark:bg-[#0c1527] rounded-2xl max-w-md w-full p-6 shadow-2xl border border-slate-200 dark:border-slate-700 space-y-4">
        <div class="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
          <div class="flex items-center gap-2.5">
            <img src="assets/apple-touch-icon.png" alt="GRAFSIS iOS" class="w-10 h-10 rounded-xl border border-slate-200 shadow-xs">
            <div>
              <h3 class="text-sm font-black text-slate-800 dark:text-slate-100">Instalar GRAFSIS no iPhone / iPad</h3>
              <p class="text-[11px] text-slate-500">App em Tela Cheia com ícone oficial (Grátis • Sem App Store)</p>
            </div>
          </div>
          <button type="button" onclick="document.getElementById('grafsis-ios-guide-modal').remove()" class="text-slate-400 hover:text-slate-600 text-xl font-bold cursor-pointer">&times;</button>
        </div>
        <ol class="space-y-2.5 text-xs text-slate-700 dark:text-slate-300">
          <li class="flex items-start gap-2.5">
            <span class="w-5 h-5 rounded-full bg-blue-600 text-white font-black text-[11px] flex items-center justify-center shrink-0">1</span>
            <span>No iPhone ou iPad, abra o navegador <strong>Safari</strong> e acesse <strong>grafsis.com.br</strong>.</span>
          </li>
          <li class="flex items-start gap-2.5">
            <span class="w-5 h-5 rounded-full bg-blue-600 text-white font-black text-[11px] flex items-center justify-center shrink-0">2</span>
            <span>Toque no botão <strong>Compartilhar</strong> (quadrado com seta para cima na barra inferior do Safari).</span>
          </li>
          <li class="flex items-start gap-2.5">
            <span class="w-5 h-5 rounded-full bg-blue-600 text-white font-black text-[11px] flex items-center justify-center shrink-0">3</span>
            <span>Role para baixo e toque em <strong>Adicionar à Tela de Início</strong> → <strong>Adicionar</strong>.</span>
          </li>
        </ol>
        <div class="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 text-[11px] text-emerald-800 dark:text-emerald-300">
          Pronto! O ícone oficial 3D do <strong>GRAFSIS</strong> aparecerá na tela inicial do seu iPhone e abrirá em modo aplicativo (tela cheia, sem barra do navegador).
        </div>
        <button type="button" onclick="document.getElementById('grafsis-ios-guide-modal').remove()" class="w-full py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-black cursor-pointer">Entendi</button>
      </div>
    `;
    document.body.appendChild(modal);
  },

  downloadPdfManual() {
    const a = document.createElement('a');
    a.href = this.PDF_PATH;
    a.download = 'Manual_Usuario_GRAFSIS_v1.005.pdf';
    a.target = '_blank';
    document.body.appendChild(a);
    a.click();
    a.remove();
  },

  openHelpModal(initialTab = 'inicio') {
    this.stopTour();
    this.activeTab = initialTab || 'inicio';
    this.searchQuery = '';
    const existing = document.getElementById('grafsis-help-modal');
    if (existing) existing.remove();

    const version = (window.GRAFSIS_CONFIG && window.GRAFSIS_CONFIG.VERSION) ? `v${window.GRAFSIS_CONFIG.VERSION}` : 'v1.005';

    const modal = document.createElement('div');
    modal.id = 'grafsis-help-modal';
    modal.className = 'fixed inset-0 z-[70] bg-slate-900/65 backdrop-blur-xs flex items-center justify-center p-3 sm:p-5';
    modal.onclick = (e) => {
      if (e.target === modal) this.closeHelpModal();
    };

    modal.innerHTML = `
      <div class="bg-white dark:bg-[#0c1527] rounded-2xl shadow-2xl border border-slate-200 dark:border-slate-700 w-full max-w-5xl max-h-[90vh] flex flex-col overflow-hidden">
        <!-- Cabeçalho -->
        <div class="px-5 py-4 bg-gradient-to-r from-[#0b2545] via-blue-900 to-indigo-900 text-white flex flex-col sm:flex-row sm:items-center justify-between gap-3 shrink-0">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-xl bg-white/15 border border-white/25 flex items-center justify-center text-xl shrink-0">📘</div>
            <div>
              <div class="flex items-center gap-2 flex-wrap">
                <h2 class="text-base sm:text-lg font-black tracking-tight">Central de Ajuda e Tutorial GRAFSIS</h2>
                <span class="px-2 py-0.5 rounded-md bg-emerald-400/20 border border-emerald-300/40 text-emerald-200 text-[10px] font-mono font-black">${this.esc(version)}</span>
              </div>
              <p class="text-xs text-blue-100/85">Guia completo de todas as telas, passo a passo operacional, tour guiado e Manual em PDF</p>
            </div>
          </div>
          <div class="flex items-center gap-2 flex-wrap">
            <button type="button" onclick="grafsisHelp.startTour()" class="px-3 py-2 rounded-xl bg-amber-400 hover:bg-amber-300 text-slate-900 text-xs font-black shadow transition cursor-pointer flex items-center gap-1.5" title="Iniciar apresentação guiada destacando os botões da tela">
              <span>✨</span>
              <span>Iniciar Tour Guiado</span>
            </button>
            <button type="button" onclick="grafsisHelp.downloadPdfManual()" class="px-3 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-white text-xs font-black shadow transition cursor-pointer flex items-center gap-1.5" title="Baixar Manual Completo do Usuário em PDF">
              <span>📄</span>
              <span>Manual PDF</span>
            </button>
            <button type="button" onclick="grafsisHelp.closeHelpModal()" class="w-9 h-9 rounded-xl bg-white/10 hover:bg-white/20 text-white flex items-center justify-center text-xl font-bold cursor-pointer" title="Fechar (ESC)">&times;</button>
          </div>
        </div>

        <!-- Abas e Busca -->
        <div class="px-5 py-3 bg-slate-50 dark:bg-slate-900/70 border-b border-slate-200 dark:border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-3 shrink-0">
          <div class="flex items-center gap-1.5 overflow-x-auto pb-0.5" id="grafsis-help-tabs">
            ${this._renderTabBtn('inicio', '🚀 Início Rápido')}
            ${this._renderTabBtn('telas', '🖥️ Todas as Telas')}
            ${this._renderTabBtn('passos', '🧭 Passo a Passo')}
            ${this._renderTabBtn('perfis', '👥 Perfis e Permissões')}
            ${this._renderTabBtn('faq', '❓ Dúvidas (FAQ)')}
          </div>
          <div class="relative w-full md:w-64 shrink-0">
            <input type="text" id="grafsis-help-search" oninput="grafsisHelp.setSearch(this.value)" placeholder="Buscar assunto, tela ou botão..." class="w-full pl-8 pr-3 py-1.5 text-xs rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-800 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-500">
            <svg class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path></svg>
          </div>
        </div>

        <!-- Corpo -->
        <div id="grafsis-help-body" class="p-5 overflow-y-auto flex-1 space-y-4 bg-[#f8fafc] dark:bg-[#080e1a]"></div>

        <!-- Rodapé -->
        <div class="px-5 py-3 bg-white dark:bg-[#0c1527] border-t border-slate-200 dark:border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs text-slate-500 shrink-0">
          <div class="flex items-center gap-2 flex-wrap">
            <span>Atalho rápido: pressione <kbd class="px-1.5 py-0.5 bg-slate-100 dark:bg-slate-800 border border-slate-300 dark:border-slate-700 rounded font-mono text-[10px] font-bold">F1</kbd> em qualquer tela.</span>
            <span class="hidden sm:inline">&bull;</span>
            <a href="https://wa.me/5569999221336" target="_blank" rel="noopener" class="text-emerald-600 dark:text-emerald-400 font-bold hover:underline">Suporte WhatsApp: (69) 99922-1336</a>
          </div>
          <div class="flex items-center gap-2">
            <button type="button" onclick="grafsisHelp.openPdfManual()" class="px-3 py-1.5 rounded-lg bg-blue-50 hover:bg-blue-100 text-blue-700 font-bold border border-blue-200 cursor-pointer">Abrir Manual em Nova Aba</button>
            <button type="button" onclick="grafsisHelp.closeHelpModal()" class="px-3 py-1.5 rounded-lg bg-slate-200 hover:bg-slate-300 dark:bg-slate-800 dark:hover:bg-slate-700 text-slate-700 dark:text-slate-200 font-bold cursor-pointer">Fechar</button>
          </div>
        </div>
      </div>
    `;

    document.body.appendChild(modal);
    this.renderBody();
  },

  _renderTabBtn(id, label) {
    const active = this.activeTab === id;
    const cls = active
      ? 'bg-blue-600 text-white border-blue-600 shadow-xs'
      : 'bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-700';
    return `<button type="button" data-help-tab="${id}" onclick="grafsisHelp.switchTab('${id}')" class="px-3 py-1.5 rounded-xl text-xs font-bold border transition whitespace-nowrap cursor-pointer ${cls}">${label}</button>`;
  },

  switchTab(tab) {
    this.activeTab = tab;
    const tabsEl = document.getElementById('grafsis-help-tabs');
    if (tabsEl) {
      tabsEl.innerHTML = [
        this._renderTabBtn('inicio', '🚀 Início Rápido'),
        this._renderTabBtn('telas', '🖥️ Todas as Telas'),
        this._renderTabBtn('passos', '🧭 Passo a Passo'),
        this._renderTabBtn('perfis', '👥 Perfis e Permissões'),
        this._renderTabBtn('faq', '❓ Dúvidas (FAQ)')
      ].join('');
    }
    this.renderBody();
  },

  setSearch(val) {
    this.searchQuery = String(val || '').trim().toLowerCase();
    this.renderBody();
  },

  closeHelpModal() {
    const el = document.getElementById('grafsis-help-modal');
    if (el) el.remove();
  },

  renderBody() {
    const body = document.getElementById('grafsis-help-body');
    if (!body) return;

    const q = this.searchQuery;
    if (q) {
      body.innerHTML = this._renderSearchResults(q);
      return;
    }

    switch (this.activeTab) {
      case 'telas':
        body.innerHTML = this._renderScreensTab();
        break;
      case 'passos':
        body.innerHTML = this._renderWorkflowsTab();
        break;
      case 'perfis':
        body.innerHTML = this._renderRolesTab();
        break;
      case 'faq':
        body.innerHTML = this._renderFaqTab();
        break;
      default:
        body.innerHTML = this._renderInicioTab();
        break;
    }
  },

  _renderInicioTab() {
    return `
      <div class="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <div class="lg:col-span-2 bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-5 shadow-xs space-y-3">
          <div class="flex items-center gap-2">
            <span class="px-2.5 py-1 rounded-lg bg-blue-100 text-blue-700 text-[11px] font-black uppercase">Bem-vindo ao GRAFSIS</span>
            <span class="text-xs text-slate-400">Fluxo Operacional Completo</span>
          </div>
          <h3 class="text-base font-black text-slate-800 dark:text-slate-100">Da criação do orçamento até a entrega assinada em 5 etapas</h3>
          <p class="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
            O GRAFSIS integra vendas, comunicação visual, impressão 3D, produção em Kanban, aprovação digital pelo WhatsApp e controle financeiro em uma única plataforma 100% online.
          </p>
          <div class="grid grid-cols-1 sm:grid-cols-5 gap-2 pt-1">
            ${[
              { n: '1', t: 'Cliente', d: 'Cadastre ou selecione o cliente' },
              { n: '2', t: 'Pedido', d: 'Calcule itens (m², un. ou 3D)' },
              { n: '3', t: 'Aprovação', d: 'Envie link + PIN no WhatsApp' },
              { n: '4', t: 'Produção', d: 'Imprima O.S. e mova no Mural' },
              { n: '5', t: 'Entrega', d: 'Caixa, Recibo e Protocolo' }
            ].map(s => `
              <div class="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/70 border border-slate-200/80 dark:border-slate-700">
                <div class="w-6 h-6 rounded-full bg-blue-600 text-white text-xs font-black flex items-center justify-center mb-1.5">${s.n}</div>
                <div class="text-xs font-extrabold text-slate-800 dark:text-slate-100">${s.t}</div>
                <div class="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5 leading-snug">${s.d}</div>
              </div>
            `).join('')}
          </div>
        </div>

        <div class="bg-gradient-to-br from-emerald-50 to-teal-50 dark:from-emerald-950/40 dark:to-slate-900 rounded-2xl border border-emerald-200 dark:border-emerald-800/60 p-5 flex flex-col justify-between gap-4">
          <div class="space-y-2">
            <div class="text-2xl">📘</div>
            <h3 class="text-sm font-black text-emerald-950 dark:text-emerald-200">Manual do Usuário em PDF</h3>
            <p class="text-xs text-emerald-900/80 dark:text-emerald-300/85 leading-relaxed">
              Documento completo com todas as telas, botões, regras de negócio, 8 fases da produção, calculadoras m²/3D e matriz de permissões pronto para leitura offline ou impressão.
            </p>
          </div>
          <div class="space-y-2">
            <button type="button" onclick="grafsisHelp.downloadPdfManual()" class="w-full py-2.5 px-4 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-black shadow cursor-pointer">
              ⬇️ Baixar Manual em PDF
            </button>
            <a href="${this.APK_DOWNLOAD_URL}" target="_blank" rel="noopener" class="block text-center w-full py-2.5 px-4 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-black shadow cursor-pointer">
              📲 Baixar App Android (.APK)
            </a>
            <button type="button" onclick="grafsisHelp.openIosInstallGuide()" class="w-full py-2.5 px-4 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-xs font-black shadow cursor-pointer">
              🍎 Instalar no iPhone / iPad (iOS)
            </button>
            <button type="button" onclick="grafsisHelp.startTour()" class="w-full py-2.5 px-4 rounded-xl bg-white hover:bg-amber-50 text-amber-800 border border-amber-300 text-xs font-black cursor-pointer">
              ✨ Fazer Tour Interativo na Tela
            </button>
          </div>
        </div>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <button type="button" onclick="grafsisHelp.switchTab('telas')" class="text-left p-4 bg-white dark:bg-[#0c1527] hover:border-blue-400 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs transition cursor-pointer">
          <div class="text-lg mb-1">🖥️</div>
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">Guia de Todas as Telas</div>
          <div class="text-[11px] text-slate-500 mt-1">11 módulos explicados em detalhes</div>
        </button>
        <button type="button" onclick="grafsisHelp.switchTab('passos')" class="text-left p-4 bg-white dark:bg-[#0c1527] hover:border-blue-400 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs transition cursor-pointer">
          <div class="text-lg mb-1">🧭</div>
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">Tutoriais Passo a Passo</div>
          <div class="text-[11px] text-slate-500 mt-1">Pedidos, O.S., Caixa, 3D e Entrega</div>
        </button>
        <button type="button" onclick="grafsisHelp.switchTab('perfis')" class="text-left p-4 bg-white dark:bg-[#0c1527] hover:border-blue-400 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs transition cursor-pointer">
          <div class="text-lg mb-1">👥</div>
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">Perfis e Permissões</div>
          <div class="text-[11px] text-slate-500 mt-1">O que cada operador pode fazer</div>
        </button>
        <button type="button" onclick="grafsisHelp.switchTab('faq')" class="text-left p-4 bg-white dark:bg-[#0c1527] hover:border-blue-400 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs transition cursor-pointer">
          <div class="text-lg mb-1">❓</div>
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">Perguntas Frequentes</div>
          <div class="text-[11px] text-slate-500 mt-1">Soluções rápidas para dúvidas comuns</div>
        </button>
      </div>
    `;
  },

  _renderScreensTab() {
    return `
      <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
        ${this.screensGuide.map(s => `
          <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-4 shadow-xs space-y-2.5">
            <div class="flex items-start justify-between gap-2">
              <div class="flex items-center gap-2">
                <span class="text-lg">${s.icon}</span>
                <h4 class="text-sm font-black text-slate-800 dark:text-slate-100">${this.esc(s.title)}</h4>
              </div>
              <span class="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 text-[10px] font-bold shrink-0">${this.esc(s.badge)}</span>
            </div>
            <p class="text-xs font-semibold text-blue-700 dark:text-sky-400">${this.esc(s.summary)}</p>
            <ul class="space-y-1.5 text-xs text-slate-600 dark:text-slate-300 list-disc pl-4 leading-relaxed">
              ${s.bullets.map(b => `<li>${this.esc(b)}</li>`).join('')}
            </ul>
          </div>
        `).join('')}
      </div>
    `;
  },

  _renderWorkflowsTab() {
    return `
      <div class="space-y-4">
        ${this.workflows.map((w, idx) => `
          <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-5 shadow-xs">
            <div class="flex items-center justify-between gap-2 mb-3">
              <h4 class="text-sm font-black text-slate-800 dark:text-slate-100">${idx + 1}. ${this.esc(w.title)}</h4>
              <span class="px-2.5 py-0.5 rounded-full bg-blue-50 dark:bg-blue-950/60 text-blue-700 dark:text-blue-300 border border-blue-200 dark:border-blue-800 text-[10px] font-black">${this.esc(w.tag)}</span>
            </div>
            <ol class="space-y-2">
              ${w.steps.map((st, i) => `
                <li class="flex items-start gap-2.5 text-xs text-slate-700 dark:text-slate-300 leading-relaxed">
                  <span class="w-5 h-5 rounded-full bg-slate-100 dark:bg-slate-800 text-blue-700 dark:text-sky-400 font-black text-[11px] flex items-center justify-center shrink-0 mt-0.5">${i + 1}</span>
                  <span>${this.esc(st)}</span>
                </li>
              `).join('')}
            </ol>
          </div>
        `).join('')}
      </div>
    `;
  },

  _renderRolesTab() {
    return `
      <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-5 shadow-xs space-y-4">
        <div>
          <h3 class="text-sm font-black text-slate-800 dark:text-slate-100">Hierarquia de Perfis de Acesso (RBAC)</h3>
          <p class="text-xs text-slate-500 mt-0.5">Cada operador visualiza apenas os menus e ações liberados para o seu cargo.</p>
        </div>
        <div class="space-y-2.5">
          ${this.rolesMatrix.map(r => `
            <div class="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-700 flex flex-col sm:flex-row sm:items-center gap-3">
              <div class="sm:w-44 shrink-0">
                <span class="inline-block px-2.5 py-1 rounded-lg text-[11px] font-black ${r.badge}">${this.esc(r.role)}</span>
                <div class="text-xs font-bold text-slate-700 dark:text-slate-200 mt-1">${this.esc(r.label)}</div>
              </div>
              <div class="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">${this.esc(r.access)}</div>
            </div>
          `).join('')}
        </div>
      </div>
    `;
  },

  _renderFaqTab() {
    return `
      <div class="space-y-3">
        ${this.faqs.map(f => `
          <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-4 shadow-xs">
            <h4 class="text-xs sm:text-sm font-black text-slate-800 dark:text-slate-100 flex items-start gap-2">
              <span class="text-blue-600">Q:</span>
              <span>${this.esc(f.q)}</span>
            </h4>
            <p class="text-xs text-slate-600 dark:text-slate-300 mt-2 pl-5 leading-relaxed">${this.esc(f.a)}</p>
          </div>
        `).join('')}
      </div>
    `;
  },

  _renderSearchResults(q) {
    const matchedScreens = this.screensGuide.filter(s =>
      (s.title + ' ' + s.summary + ' ' + s.bullets.join(' ')).toLowerCase().includes(q)
    );
    const matchedWorkflows = this.workflows.filter(w =>
      (w.title + ' ' + w.steps.join(' ')).toLowerCase().includes(q)
    );
    const matchedFaqs = this.faqs.filter(f =>
      (f.q + ' ' + f.a).toLowerCase().includes(q)
    );

    const total = matchedScreens.length + matchedWorkflows.length + matchedFaqs.length;
    if (total === 0) {
      return `
        <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-8 text-center">
          <div class="text-2xl mb-2">🔍</div>
          <div class="text-sm font-bold text-slate-700 dark:text-slate-200">Nenhum resultado para "${this.esc(q)}"</div>
          <p class="text-xs text-slate-500 mt-1">Tente buscar por: pedido, O.S., WhatsApp, 3D, caixa, cliente, mural, financeiro ou PDF.</p>
        </div>
      `;
    }

    let html = `<div class="text-xs font-bold text-slate-500">Encontrados ${total} resultado(s) para "${this.esc(q)}":</div>`;
    if (matchedScreens.length) {
      html += `<div class="grid grid-cols-1 md:grid-cols-2 gap-3">` + matchedScreens.map(s => `
        <div class="bg-white dark:bg-[#0c1527] rounded-xl border border-slate-200 dark:border-slate-800 p-4 space-y-1.5">
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">${s.icon} ${this.esc(s.title)}</div>
          <p class="text-xs text-blue-700 dark:text-sky-400 font-semibold">${this.esc(s.summary)}</p>
          <ul class="text-xs text-slate-600 dark:text-slate-300 list-disc pl-4 space-y-1">${s.bullets.map(b => `<li>${this.esc(b)}</li>`).join('')}</ul>
        </div>
      `).join('') + `</div>`;
    }
    if (matchedWorkflows.length) {
      html += matchedWorkflows.map(w => `
        <div class="bg-white dark:bg-[#0c1527] rounded-xl border border-slate-200 dark:border-slate-800 p-4">
          <div class="text-xs font-black text-slate-800 dark:text-slate-100 mb-2">🧭 ${this.esc(w.title)}</div>
          <ol class="text-xs text-slate-600 dark:text-slate-300 list-decimal pl-4 space-y-1">${w.steps.map(st => `<li>${this.esc(st)}</li>`).join('')}</ol>
        </div>
      `).join('');
    }
    if (matchedFaqs.length) {
      html += matchedFaqs.map(f => `
        <div class="bg-white dark:bg-[#0c1527] rounded-xl border border-slate-200 dark:border-slate-800 p-4">
          <div class="text-xs font-black text-slate-800 dark:text-slate-100">❓ ${this.esc(f.q)}</div>
          <p class="text-xs text-slate-600 dark:text-slate-300 mt-1">${this.esc(f.a)}</p>
        </div>
      `).join('');
    }
    return html;
  },

  // ============================================================================
  // TOUR GUIADO INTERATIVO (Spotlight sobre os elementos reais do GRAFSIS)
  // ============================================================================
  startTour() {
    this.closeHelpModal();
    this.activeTourSteps = this.tourSteps.filter(step => {
      const el = document.querySelector(step.selector);
      if (!el) return false;
      const rect = el.getBoundingClientRect();
      return rect.width > 0 && rect.height > 0;
    });
    if (this.activeTourSteps.length === 0) {
      alert('Faça login no sistema para iniciar o Tour Guiado.');
      return;
    }
    this.tourIndex = 0;
    this.tourActive = true;
    this._renderTourStep();
  },

  nextTourStep() {
    if (this.tourIndex < this.activeTourSteps.length - 1) {
      this.tourIndex++;
      this._renderTourStep();
    } else {
      this.stopTour();
    }
  },

  prevTourStep() {
    if (this.tourIndex > 0) {
      this.tourIndex--;
      this._renderTourStep();
    }
  },

  stopTour() {
    this.tourActive = false;
    const ov = document.getElementById('grafsis-tour-overlay');
    if (ov) ov.remove();
  },

  _renderTourStep() {
    const old = document.getElementById('grafsis-tour-overlay');
    if (old) old.remove();

    const step = this.activeTourSteps[this.tourIndex];
    const target = document.querySelector(step.selector);
    if (!target) {
      this.stopTour();
      return;
    }

    target.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'nearest' });
    const rect = target.getBoundingClientRect();
    const pad = 6;
    const hlTop = Math.max(4, rect.top - pad);
    const hlLeft = Math.max(4, rect.left - pad);
    const hlWidth = Math.min(window.innerWidth - 8, rect.width + pad * 2);
    const hlHeight = Math.min(window.innerHeight - 8, rect.height + pad * 2);

    const cardWidth = Math.min(340, window.innerWidth - 24);
    let cardTop = hlTop + hlHeight + 14;
    if (cardTop + 190 > window.innerHeight) {
      cardTop = Math.max(12, hlTop - 190);
    }
    let cardLeft = hlLeft;
    if (cardLeft + cardWidth > window.innerWidth - 12) {
      cardLeft = Math.max(12, window.innerWidth - cardWidth - 12);
    }

    const isLast = this.tourIndex === this.activeTourSteps.length - 1;
    const overlay = document.createElement('div');
    overlay.id = 'grafsis-tour-overlay';
    overlay.className = 'fixed inset-0 z-[90]';
    overlay.innerHTML = `
      <div class="fixed inset-0 bg-slate-950/55" onclick="grafsisHelp.stopTour()"></div>
      <div style="position:fixed; top:${hlTop}px; left:${hlLeft}px; width:${hlWidth}px; height:${hlHeight}px; border-radius:14px; border:3px solid #38bdf8; box-shadow:0 0 0 9999px rgba(15,23,42,0.58), 0 0 24px rgba(56,189,248,0.65); pointer-events:none; transition:all .2s ease;"></div>
      <div style="position:fixed; top:${cardTop}px; left:${cardLeft}px; width:${cardWidth}px;" class="bg-white dark:bg-[#0c1527] rounded-2xl shadow-2xl border border-slate-200 dark:border-slate-700 p-4 z-[95]">
        <div class="flex items-center justify-between mb-1.5">
          <span class="px-2 py-0.5 rounded-full bg-blue-100 text-blue-700 text-[10px] font-black uppercase">Passo ${this.tourIndex + 1} de ${this.activeTourSteps.length}</span>
          <button type="button" onclick="grafsisHelp.stopTour()" class="text-xs font-bold text-slate-400 hover:text-slate-600 cursor-pointer">Pular &times;</button>
        </div>
        <h4 class="text-sm font-black text-slate-800 dark:text-slate-100">${this.esc(step.title)}</h4>
        <p class="text-xs text-slate-600 dark:text-slate-300 mt-1.5 leading-relaxed">${this.esc(step.text)}</p>
        <div class="flex items-center justify-between gap-2 mt-4 pt-3 border-t border-slate-100 dark:border-slate-800">
          <button type="button" onclick="grafsisHelp.prevTourStep()" ${this.tourIndex === 0 ? 'disabled' : ''} class="px-3 py-1.5 rounded-xl text-xs font-bold border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 disabled:opacity-40 cursor-pointer">← Anterior</button>
          <button type="button" onclick="grafsisHelp.nextTourStep()" class="px-4 py-1.5 rounded-xl text-xs font-black bg-blue-600 hover:bg-blue-700 text-white shadow cursor-pointer">${isLast ? 'Concluir Tour ✓' : 'Próximo →'}</button>
        </div>
      </div>
    `;
    document.body.appendChild(overlay);
  }
};

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', () => window.grafsisHelp.init());
} else {
  window.grafsisHelp.init();
}
