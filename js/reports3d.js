/* ==============================================================================
   GRAFSIS - Relatórios Gerenciais A4 (O.S. 1 Folha por Item) & Precificador 3D
   v1.003 - Impressão 3D (PLA, PETG, ABS, TPU/PTU) + Central de Relatórios
   ============================================================================== */

window.grafsis3D = {
  STORAGE_KEY: 'grafsis_3d_pricing_config',

  DEFAULT_CONFIG: {
    machineHourRate: 8.00,      // R$/hora (energia elétrica + depreciação + manutenção)
    wastePercent: 10,           // % perda (suportes, saia/brim, margem de falha)
    defaultMarkupPercent: 120,  // % margem de lucro sobre o custo
    materials: {
      PLA:      { label: 'PLA (Padrão / Uso Geral)',     pricePerKg: 110.00, factor: 1.00 },
      PETG:     { label: 'PETG (Resistente / Externo)',  pricePerKg: 135.00, factor: 1.15 },
      ABS:      { label: 'ABS (Alta Temp. / Técnico)',   pricePerKg: 145.00, factor: 1.25 },
      TPU:      { label: 'TPU / PTU (Flexível)',         pricePerKg: 190.00, factor: 1.40 },
      PLA_SILK: { label: 'PLA Silk / Especial',          pricePerKg: 155.00, factor: 1.20 },
      RESINA:   { label: 'Resina SLA (Alta Precisão)',   pricePerKg: 240.00, factor: 1.50 }
    }
  },

  COLOR_OPTIONS: [
    { qty: 1, extraPct: 0,  label: '1 Cor (Monocromático)' },
    { qty: 2, extraPct: 15, label: '2 Cores (+15% purga/troca)' },
    { qty: 3, extraPct: 25, label: '3 Cores (+25% AMS)' },
    { qty: 4, extraPct: 35, label: '4 Cores (+35% AMS)' },
    { qty: 5, extraPct: 50, label: '5+ Cores (+50% Multicolor)' }
  ],

  QUALITY_OPTIONS: [
    { id: 'rascunho', label: 'Rascunho (0.28mm)',        factor: 0.90 },
    { id: 'padrao',   label: 'Padrão (0.20mm)',          factor: 1.00 },
    { id: 'alta',     label: 'Alta Qualidade (0.12mm)',  factor: 1.25 },
    { id: 'ultra',    label: 'Ultra Fina (0.08mm)',      factor: 1.45 }
  ],

  getConfig() {
    try {
      const saved = JSON.parse(localStorage.getItem(this.STORAGE_KEY) || '{}');
      const mergedMaterials = {};
      Object.keys(this.DEFAULT_CONFIG.materials).forEach(k => {
        mergedMaterials[k] = {
          ...this.DEFAULT_CONFIG.materials[k],
          ...(saved.materials && saved.materials[k] ? saved.materials[k] : {})
        };
      });
      return {
        machineHourRate: Number(saved.machineHourRate ?? this.DEFAULT_CONFIG.machineHourRate),
        wastePercent: Number(saved.wastePercent ?? this.DEFAULT_CONFIG.wastePercent),
        defaultMarkupPercent: Number(saved.defaultMarkupPercent ?? this.DEFAULT_CONFIG.defaultMarkupPercent),
        materials: mergedMaterials
      };
    } catch (e) {
      return JSON.parse(JSON.stringify(this.DEFAULT_CONFIG));
    }
  },

  saveConfig(cfg) {
    try {
      localStorage.setItem(this.STORAGE_KEY, JSON.stringify(cfg));
    } catch (e) {}
    // Sincronização direta com a base de dados Supabase (por empresa_id + espelho de sistema)
    if (window.store && window.store.supabaseClient) {
      const currentUser = window.authModule?.getCurrentUser ? window.authModule.getCurrentUser() : null;
      const empId = (currentUser && currentUser.empresa_id) ? String(currentUser.empresa_id) : '001';
      window.store.supabaseClient
        .from('empresas_tenants')
        .update({ config_3d: cfg })
        .eq('id', empId)
        .then(() => {})
        .catch(() => {});
      if (typeof window.store.pullSystemMeta === 'function' && typeof window.store.pushSystemMeta === 'function') {
        window.store.pullSystemMeta(window.store.SYS_META_IDS.CONFIG3D).then(allCfg => {
          const map = (allCfg && typeof allCfg === 'object') ? allCfg : {};
          map[empId] = cfg;
          return window.store.pushSystemMeta(window.store.SYS_META_IDS.CONFIG3D, '__GRAFSIS_SYS_3D_COSTS__', map);
        }).catch(() => {});
      }
    }
  },

  async loadConfigFromCloud() {
    if (!window.store || !window.store.supabaseClient) return this.getConfig();
    try {
      const currentUser = window.authModule?.getCurrentUser ? window.authModule.getCurrentUser() : null;
      const empId = (currentUser && currentUser.empresa_id) ? String(currentUser.empresa_id) : '001';
      const { data } = await window.store.supabaseClient
        .from('empresas_tenants')
        .select('id, config_3d')
        .eq('id', empId)
        .maybeSingle();
      if (data && data.config_3d && typeof data.config_3d === 'object') {
        localStorage.setItem(this.STORAGE_KEY, JSON.stringify(data.config_3d));
        return this.getConfig();
      }
      if (typeof window.store.pullSystemMeta === 'function') {
        const allCfg = await window.store.pullSystemMeta(window.store.SYS_META_IDS.CONFIG3D);
        if (allCfg && allCfg[empId] && typeof allCfg[empId] === 'object') {
          localStorage.setItem(this.STORAGE_KEY, JSON.stringify(allCfg[empId]));
          return this.getConfig();
        }
      }
    } catch (e) {}
    return this.getConfig();
  },

  calculate({ material = 'PLA', gramas = 0, horas = 0, minutos = 0, coresQtd = 1, coresNomes = '', qualidade = 'padrao', markupPercent = null } = {}) {
    const cfg = this.getConfig();
    const mat = cfg.materials[material] || cfg.materials.PLA;
    const colorObj = this.COLOR_OPTIONS.find(c => Number(c.qty) === Number(coresQtd)) || this.COLOR_OPTIONS[0];
    const qualObj = this.QUALITY_OPTIONS.find(q => q.id === qualidade) || this.QUALITY_OPTIONS[1];

    const g = Math.max(0, parseFloat(gramas) || 0);
    const h = Math.max(0, parseFloat(horas) || 0);
    const m = Math.max(0, parseFloat(minutos) || 0);
    const totalHours = h + (m / 60);
    const markup = markupPercent !== null && markupPercent !== '' && !isNaN(parseFloat(markupPercent))
      ? Math.max(0, parseFloat(markupPercent))
      : cfg.defaultMarkupPercent;

    const filamentRawCost = (g / 1000) * Number(mat.pricePerKg || 110);
    const filamentCost = filamentRawCost * (1 + (cfg.wastePercent / 100));
    const machineCost = totalHours * Number(cfg.machineHourRate || 8);
    const subtotalDirect = filamentCost + machineCost;

    // Aplica fatores de dificuldade do material, resolução da camada e adicional multicolor (torre de purga)
    const adjustedCost = subtotalDirect * Number(mat.factor || 1) * Number(qualObj.factor || 1) * (1 + (colorObj.extraPct / 100));
    const unitPrice = Math.round((adjustedCost * (1 + (markup / 100))) * 100) / 100;
    const profit = Math.max(0, unitPrice - adjustedCost);

    const timeStr = (h > 0 || m > 0)
      ? `${h > 0 ? Math.floor(h) + 'h' : ''}${m > 0 ? (h > 0 ? ' ' : '') + Math.round(m) + 'min' : ''}`
      : '0min';
    const colorsDesc = coresNomes && String(coresNomes).trim()
      ? `${colorObj.qty} ${colorObj.qty === 1 ? 'Cor' : 'Cores'} (${String(coresNomes).trim()})`
      : `${colorObj.qty} ${colorObj.qty === 1 ? 'Cor' : 'Cores'}`;

    const summaryText = `3D ${material === 'TPU' ? 'TPU/PTU' : material} | ${g}g | ${timeStr} | ${colorsDesc} | ${qualObj.label}`;

    return {
      material,
      materialLabel: mat.label,
      gramas: g,
      horas: h,
      minutos: m,
      totalHours,
      timeStr,
      coresQtd: colorObj.qty,
      coresNomes: String(coresNomes || '').trim(),
      colorsDesc,
      qualidade: qualObj.id,
      qualidadeLabel: qualObj.label,
      filamentCost,
      machineCost,
      totalCost: adjustedCost,
      markupPercent: markup,
      unitPrice,
      profit,
      summaryText,
      specs3d: {
        material,
        materialLabel: mat.label,
        gramas: g,
        horas: h,
        minutos: m,
        totalHours: Number(totalHours.toFixed(2)),
        timeStr,
        coresQtd: colorObj.qty,
        coresNomes: String(coresNomes || '').trim(),
        qualidade: qualObj.id,
        qualidadeLabel: qualObj.label,
        custoEstimado: Number(adjustedCost.toFixed(2)),
        margemPct: markup
      }
    };
  },

  renderInlineSalesPanelHtml() {
    const cfg = this.getConfig();
    return `
      <div id="sales-3d-panel" class="hidden mt-2 p-3.5 bg-gradient-to-br from-violet-50 via-indigo-50/70 to-sky-50/60 border-2 border-violet-300 rounded-xl space-y-3 shadow-sm">
        <div class="flex flex-wrap items-center justify-between gap-2 border-b border-violet-200 pb-2">
          <div class="flex items-center gap-2">
            <span class="w-6 h-6 rounded-lg bg-violet-600 text-white flex items-center justify-center text-xs font-black shadow-xs">3D</span>
            <div>
              <span class="text-xs font-black text-violet-950 uppercase block leading-tight">Precificador Inteligente de Impressão 3D</span>
              <span class="text-[10px] text-violet-700 font-medium">Filamento (g) + Tempo de Impressão + Cores (AMS) + Material (PLA, PETG, ABS, TPU/PTU)</span>
            </div>
          </div>
          <div class="flex items-center gap-1.5">
            <button type="button" onclick="grafsis3D.openConfigModal()" class="px-2.5 py-1 bg-white hover:bg-violet-100 text-violet-800 border border-violet-300 rounded-lg text-[10px] font-bold transition cursor-pointer" title="Configurar R$/kg, taxa hora máquina e margem">
              ⚙️ Custos 3D
            </button>
            <button type="button" onclick="grafsis3D.toggleSalesPanel(false)" class="px-2 py-1 bg-white/80 hover:bg-rose-50 text-slate-500 hover:text-rose-600 border border-slate-200 rounded-lg text-[10px] font-bold transition cursor-pointer" title="Fechar modo 3D">
              ✕ Sair do 3D
            </button>
          </div>
        </div>

        <div class="grid grid-cols-2 sm:grid-cols-6 gap-2">
          <div class="col-span-2 sm:col-span-2">
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Material / Filamento</label>
            <select id="item-3d-material" onchange="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white text-xs font-bold text-slate-800">
              ${Object.entries(cfg.materials).map(([k, m]) => `<option value="${k}">${m.label} (R$ ${Number(m.pricePerKg).toFixed(0)}/kg)</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Filamento (g)</label>
            <input type="number" id="item-3d-gramas" min="0" step="1" value="50" oninput="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white font-mono text-xs font-bold text-slate-800" placeholder="Ex: 85">
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Tempo (Horas)</label>
            <input type="number" id="item-3d-horas" min="0" step="1" value="2" oninput="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white font-mono text-xs font-bold text-slate-800" placeholder="Ex: 3">
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Tempo (Min)</label>
            <input type="number" id="item-3d-minutos" min="0" max="59" step="5" value="0" oninput="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white font-mono text-xs font-bold text-slate-800" placeholder="Ex: 30">
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Margem (%)</label>
            <input type="number" id="item-3d-markup" min="0" step="10" value="${cfg.defaultMarkupPercent}" oninput="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white font-mono text-xs font-bold text-emerald-700" placeholder="120">
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-2">
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Cores de Filamento (Multicolor)</label>
            <select id="item-3d-cores" onchange="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white text-xs font-bold text-slate-800">
              ${this.COLOR_OPTIONS.map(c => `<option value="${c.qty}">${c.label}</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Qualidade / Camada</label>
            <select id="item-3d-qualidade" onchange="grafsis3D.updateSalesInline3D()" class="w-full p-2 border border-violet-300 rounded-lg bg-white text-xs font-bold text-slate-800">
              ${this.QUALITY_OPTIONS.map(q => `<option value="${q.id}" ${q.id === 'padrao' ? 'selected' : ''}>${q.label}</option>`).join('')}
            </select>
          </div>
          <div>
            <label class="block text-[10px] uppercase font-bold text-violet-900 mb-1">Nomes das Cores (Opcional)</label>
            <input type="text" id="item-3d-cores-nomes" oninput="grafsis3D.updateSalesInline3D()" placeholder="Ex: Preto, Branco, Dourado" class="w-full p-2 border border-violet-300 rounded-lg bg-white text-xs text-slate-800">
          </div>
        </div>

        <div id="item-3d-breakdown" class="p-2.5 bg-white/90 rounded-lg border border-violet-200 flex flex-wrap items-center justify-between gap-2 text-[11px]">
          <span class="text-slate-500">Informe gramas e tempo para calcular...</span>
        </div>
      </div>
    `;
  },

  toggleSalesPanel(forceState = null) {
    const panel = document.getElementById('sales-3d-panel');
    if (!panel) return;
    const willShow = forceState !== null ? !!forceState : panel.classList.contains('hidden');
    if (willShow) {
      panel.classList.remove('hidden');
      const typeHidden = document.getElementById('item-type');
      const typeDisplay = document.getElementById('item-type-display');
      if (typeHidden) typeHidden.value = '3d';
      if (typeDisplay) typeDisplay.value = 'Impressão 3D (Filamento + Tempo)';
      if (window.salesModule && window.salesModule.toggleDimensionInputs) {
        window.salesModule.toggleDimensionInputs();
      }
      this.updateSalesInline3D();
    } else {
      panel.classList.add('hidden');
      const typeHidden = document.getElementById('item-type');
      const typeDisplay = document.getElementById('item-type-display');
      const prodSel = document.getElementById('item-prod-select');
      if (prodSel && prodSel.value && window.salesModule) {
        window.salesModule.handleProdSelect(prodSel);
      } else {
        if (typeHidden) typeHidden.value = 'm2';
        if (typeDisplay) typeDisplay.value = 'm² (X x Y)';
        if (window.salesModule) {
          window.salesModule.toggleDimensionInputs();
          window.salesModule.calcPiecePrice();
        }
      }
    }
  },

  isSalesPanelActive() {
    const panel = document.getElementById('sales-3d-panel');
    return !!(panel && !panel.classList.contains('hidden'));
  },

  readSalesInlineParams() {
    return {
      material: document.getElementById('item-3d-material')?.value || 'PLA',
      gramas: document.getElementById('item-3d-gramas')?.value || 0,
      horas: document.getElementById('item-3d-horas')?.value || 0,
      minutos: document.getElementById('item-3d-minutos')?.value || 0,
      coresQtd: document.getElementById('item-3d-cores')?.value || 1,
      coresNomes: document.getElementById('item-3d-cores-nomes')?.value || '',
      qualidade: document.getElementById('item-3d-qualidade')?.value || 'padrao',
      markupPercent: document.getElementById('item-3d-markup')?.value
    };
  },

  updateSalesInline3D() {
    if (!this.isSalesPanelActive()) return;
    const res = this.calculate(this.readSalesInlineParams());

    const priceInput = document.getElementById('item-price');
    if (priceInput) {
      priceInput.value = res.unitPrice.toFixed(2);
    }
    const breakdownEl = document.getElementById('item-3d-breakdown');
    if (breakdownEl) {
      const fmt = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      breakdownEl.innerHTML = `
        <div class="flex flex-wrap items-center gap-3 text-slate-700 font-medium">
          <span>🧵 Filamento: <strong class="font-mono">R$ ${fmt(res.filamentCost)}</strong></span>
          <span>⚡ Máquina/Energia: <strong class="font-mono">R$ ${fmt(res.machineCost)}</strong></span>
          <span>📊 Custo Real: <strong class="font-mono text-amber-700">R$ ${fmt(res.totalCost)}</strong></span>
          <span>💰 Lucro Est.: <strong class="font-mono text-emerald-700">R$ ${fmt(res.profit)}</strong></span>
        </div>
        <div class="px-2.5 py-1 rounded-lg bg-violet-600 text-white font-mono font-black text-xs shadow-xs">
          Sugerido: R$ ${fmt(res.unitPrice)} / un
        </div>
      `;
    }

    if (window.salesModule && window.salesModule.calcPiecePrice) {
      window.salesModule.calcPiecePrice();
    }
  },

  openConfigModal() {
    const modalId = 'grafsis-3d-config-modal';
    document.getElementById(modalId)?.remove();
    const cfg = this.getConfig();

    const modalHtml = `
      <div id="${modalId}" class="fixed inset-0 z-[80] bg-slate-950/70 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto">
        <div class="bg-white dark:bg-slate-900 rounded-2xl max-w-lg w-full p-6 shadow-2xl border border-violet-200 dark:border-slate-700 space-y-4">
          <div class="flex justify-between items-center pb-3 border-b border-slate-100 dark:border-slate-800">
            <div>
              <h3 class="text-base font-black text-slate-800 dark:text-white flex items-center gap-2">⚙️ Parâmetros de Custo — Impressão 3D</h3>
              <p class="text-xs text-slate-500">Defina os valores de R$/kg por filamento, custo hora máquina e margem padrão.</p>
            </div>
            <button type="button" onclick="document.getElementById('${modalId}').remove()" class="text-slate-400 hover:text-slate-600 text-xl font-bold cursor-pointer">&times;</button>
          </div>

          <form onsubmit="grafsis3D.handleConfigSave(event)" class="space-y-4">
            <div class="grid grid-cols-3 gap-3">
              <div>
                <label class="block text-[11px] font-bold text-slate-700 dark:text-slate-300 mb-1">Hora Máquina (R$/h)</label>
                <input type="number" step="0.50" min="0" id="cfg3d-hour" value="${cfg.machineHourRate}" class="w-full px-3 py-2 border rounded-lg text-xs font-mono font-bold">
              </div>
              <div>
                <label class="block text-[11px] font-bold text-slate-700 dark:text-slate-300 mb-1">Perda / Suporte (%)</label>
                <input type="number" step="1" min="0" id="cfg3d-waste" value="${cfg.wastePercent}" class="w-full px-3 py-2 border rounded-lg text-xs font-mono font-bold">
              </div>
              <div>
                <label class="block text-[11px] font-bold text-slate-700 dark:text-slate-300 mb-1">Margem Padrão (%)</label>
                <input type="number" step="5" min="0" id="cfg3d-markup" value="${cfg.defaultMarkupPercent}" class="w-full px-3 py-2 border rounded-lg text-xs font-mono font-bold text-emerald-700">
              </div>
            </div>

            <div class="space-y-2">
              <h4 class="text-xs font-black uppercase text-violet-700">Preço do Filamento (R$ por Kg) & Fator de Dificuldade</h4>
              <div class="grid grid-cols-1 gap-2 max-h-60 overflow-y-auto pr-1">
                ${Object.entries(cfg.materials).map(([k, m]) => `
                  <div class="grid grid-cols-12 gap-2 items-center p-2 bg-slate-50 dark:bg-slate-800 rounded-lg border border-slate-200 dark:border-slate-700">
                    <div class="col-span-6 text-xs font-bold text-slate-700 dark:text-slate-200">${m.label}</div>
                    <div class="col-span-3">
                      <label class="text-[9px] text-slate-400 block">R$ / kg</label>
                      <input type="number" step="1" min="1" id="cfg3d-price-${k}" value="${m.pricePerKg}" class="w-full px-2 py-1 border rounded text-xs font-mono font-bold">
                    </div>
                    <div class="col-span-3">
                      <label class="text-[9px] text-slate-400 block">Fator (x)</label>
                      <input type="number" step="0.05" min="0.5" id="cfg3d-factor-${k}" value="${m.factor}" class="w-full px-2 py-1 border rounded text-xs font-mono font-bold">
                    </div>
                  </div>
                `).join('')}
              </div>
            </div>

            <div class="flex justify-end gap-2 pt-3 border-t border-slate-100 dark:border-slate-800">
              <button type="button" onclick="document.getElementById('${modalId}').remove()" class="px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-bold cursor-pointer">Cancelar</button>
              <button type="submit" class="px-5 py-2 bg-violet-600 hover:bg-violet-700 text-white rounded-xl text-xs font-black shadow cursor-pointer">Salvar Custos 3D</button>
            </div>
          </form>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', modalHtml);
  },

  handleConfigSave(e) {
    e.preventDefault();
    const cfg = this.getConfig();
    cfg.machineHourRate = parseFloat(document.getElementById('cfg3d-hour')?.value) || 8;
    cfg.wastePercent = parseFloat(document.getElementById('cfg3d-waste')?.value) || 10;
    cfg.defaultMarkupPercent = parseFloat(document.getElementById('cfg3d-markup')?.value) || 120;
    Object.keys(cfg.materials).forEach(k => {
      cfg.materials[k].pricePerKg = parseFloat(document.getElementById(`cfg3d-price-${k}`)?.value) || cfg.materials[k].pricePerKg;
      cfg.materials[k].factor = parseFloat(document.getElementById(`cfg3d-factor-${k}`)?.value) || cfg.materials[k].factor;
    });
    this.saveConfig(cfg);
    document.getElementById('grafsis-3d-config-modal')?.remove();
    if (this.isSalesPanelActive()) this.updateSalesInline3D();
    if (document.getElementById('calc3d-modal')) this.updateStandaloneCalc();
    if (window.grafsisAlert) window.grafsisAlert('✅ Parâmetros de precificação 3D salvos com sucesso!', 'GRAFSIS - Impressão 3D');
  },

  _standaloneLayoutDataUrl: '',
  _standaloneLayoutName: '',
  _standaloneLayoutType: '', // 'image' | 'file' | 'drive'
  _lastCreatedOrder: null,

  openStandaloneCalculatorModal() {
    const modalId = 'calc3d-modal';
    document.getElementById(modalId)?.remove();
    const cfg = this.getConfig();
    this._standaloneLayoutDataUrl = '';
    this._standaloneLayoutName = '';
    this._standaloneLayoutType = '';
    this._lastCreatedOrder = null;
    this.loadConfigFromCloud().then(cloudCfg => {
      if (!document.getElementById(modalId) || !cloudCfg) return;
      const mk = document.getElementById('calc3d-markup');
      if (mk && mk.value === String(cfg.defaultMarkupPercent)) {
        mk.value = cloudCfg.defaultMarkupPercent;
      }
      this.updateStandaloneCalc();
    });

    const clients = (window.store && window.store.getClients ? window.store.getClients() : []).slice()
      .sort((a, b) => String(a.nome || '').localeCompare(String(b.nome || '')));
    const defaultDate = new Date(Date.now() + 3 * 86400000).toISOString().split('T')[0];

    const modalHtml = `
      <div id="${modalId}" class="fixed inset-0 z-[70] bg-slate-950/70 backdrop-blur-sm flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
        <div class="bg-white dark:bg-slate-900 rounded-2xl max-w-3xl w-full p-5 sm:p-6 shadow-2xl border border-violet-200 dark:border-slate-700 space-y-4 my-auto max-h-[94vh] overflow-y-auto">
          <!-- Cabeçalho Limpo (Sem subtítulo riscado) -->
          <div class="flex justify-between items-center pb-3 border-b border-slate-100 dark:border-slate-800">
            <div class="flex items-center gap-3">
              <div class="w-10 h-10 rounded-xl bg-violet-600 text-white flex items-center justify-center font-black text-base shadow">3D</div>
              <h2 class="text-lg sm:text-xl font-black text-slate-800 dark:text-white tracking-tight">Calculadora Inteligente de Impressão 3D</h2>
            </div>
            <div class="flex items-center gap-2">
              <button type="button" onclick="grafsis3D.openConfigModal()" class="px-3 py-1.5 bg-violet-50 hover:bg-violet-100 text-violet-700 border border-violet-200 rounded-lg text-xs font-bold cursor-pointer">⚙️ Custos</button>
              <button type="button" onclick="document.getElementById('${modalId}').remove()" class="text-slate-400 hover:text-slate-600 text-2xl font-bold cursor-pointer">&times;</button>
            </div>
          </div>

          <!-- Parâmetros Técnicos 3D -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Material / Qualidade do Filamento</label>
              <select id="calc3d-material" onchange="grafsis3D.updateStandaloneCalc()" class="w-full px-3 py-2 border border-slate-300 rounded-xl text-sm font-bold bg-white">
                ${Object.entries(cfg.materials).map(([k, m]) => `<option value="${k}">${m.label} (R$ ${Number(m.pricePerKg).toFixed(0)}/kg)</option>`).join('')}
              </select>
            </div>
            <div>
              <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Qualidade / Resolução da Camada</label>
              <select id="calc3d-qualidade" onchange="grafsis3D.updateStandaloneCalc()" class="w-full px-3 py-2 border border-slate-300 rounded-xl text-sm font-bold bg-white">
                ${this.QUALITY_OPTIONS.map(q => `<option value="${q.id}" ${q.id === 'padrao' ? 'selected' : ''}>${q.label}</option>`).join('')}
              </select>
            </div>
            <div class="grid grid-cols-3 gap-2">
              <div>
                <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Filamento (g)</label>
                <input type="number" id="calc3d-gramas" min="0" step="1" value="" placeholder="0" oninput="grafsis3D.updateStandaloneCalc()" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-sm font-mono font-bold">
              </div>
              <div>
                <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Horas</label>
                <input type="number" id="calc3d-horas" min="0" step="1" value="" placeholder="0" oninput="grafsis3D.updateStandaloneCalc()" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-sm font-mono font-bold">
              </div>
              <div>
                <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Minutos</label>
                <input type="number" id="calc3d-minutos" min="0" max="59" step="5" value="" placeholder="0" oninput="grafsis3D.updateStandaloneCalc()" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-sm font-mono font-bold">
              </div>
            </div>
            <div class="grid grid-cols-2 gap-2">
              <div>
                <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Cores de Filamento</label>
                <select id="calc3d-cores" onchange="grafsis3D.updateStandaloneCalc()" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-sm font-bold bg-white">
                  ${this.COLOR_OPTIONS.map(c => `<option value="${c.qty}">${c.label}</option>`).join('')}
                </select>
              </div>
              <div class="grid grid-cols-2 gap-1.5">
                <div>
                  <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Qtd</label>
                  <input type="number" id="calc3d-qty" min="1" step="1" value="1" oninput="grafsis3D.updateStandaloneCalc()" class="w-full px-2 py-2 border border-slate-300 rounded-xl text-sm font-mono font-bold text-center">
                </div>
                <div>
                  <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Lucro %</label>
                  <input type="number" id="calc3d-markup" min="0" step="10" value="${cfg.defaultMarkupPercent}" oninput="grafsis3D.updateStandaloneCalc()" class="w-full px-2 py-2 border border-slate-300 rounded-xl text-sm font-mono font-bold text-emerald-700 text-center">
                </div>
              </div>
            </div>
          </div>

          <!-- Dados do Pedido (Cliente, Prazo de Entrega e Condições) -->
          <div class="grid grid-cols-1 sm:grid-cols-12 gap-2.5 p-3 bg-slate-50 dark:bg-slate-800/70 rounded-xl border border-slate-200 dark:border-slate-700">
            <div class="sm:col-span-5">
              <label class="block text-[11px] font-bold text-slate-600 dark:text-slate-300 mb-1">Cliente (para Pedido & PDF)</label>
              <select id="calc3d-cliente" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-xs font-bold bg-white text-slate-800">
                <option value="">Consumidor Final / Avulso</option>
                ${clients.map(c => `<option value="${c.id}">${window.grafsisReports ? window.grafsisReports._esc(c.nome) : c.nome}${c.cpf_cnpj ? ' (' + c.cpf_cnpj + ')' : ''}</option>`).join('')}
              </select>
            </div>
            <div class="sm:col-span-3">
              <label class="block text-[11px] font-bold text-slate-600 dark:text-slate-300 mb-1">Prazo de Entrega</label>
              <input type="date" id="calc3d-prazo" value="${defaultDate}" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-xs font-bold bg-white text-slate-800">
            </div>
            <div class="sm:col-span-4">
              <label class="block text-[11px] font-bold text-slate-600 dark:text-slate-300 mb-1">Condições de Pagamento</label>
              <select id="calc3d-condicoes" class="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-xs font-bold bg-white text-slate-800">
                <option value="PIX / À Vista">PIX / À Vista</option>
                <option value="50% Entrada + 50% na Entrega" selected>50% Entrada + 50% na Entrega</option>
                <option value="Cartão de Crédito (até 2x)">Cartão de Crédito (até 2x)</option>
                <option value="Dinheiro na Retirada">Dinheiro na Retirada</option>
                <option value="Boleto / Faturado 15 dias">Boleto / Faturado 15 dias</option>
                <option value="A Combinar">A Combinar</option>
              </select>
            </div>
          </div>

          <!-- Descrição da Peça + Upload Layout (Arquivo, Drive, Galeria, Câmera — Marcação Verde) -->
          <div>
            <label class="block text-xs font-bold text-slate-700 dark:text-slate-300 mb-1">Descrição da Peça / Cores (opcional)</label>
            <div class="flex flex-col sm:flex-row items-stretch gap-2">
              <input type="text" id="calc3d-desc" oninput="grafsis3D.updateStandaloneCalc()" placeholder="Ex: Troféu Corporativo — Preto + Dourado" class="flex-1 px-3 py-2 border border-slate-300 rounded-xl text-sm">
              <div class="flex flex-wrap items-center gap-1.5 shrink-0">
                <label class="px-2.5 py-2 bg-emerald-50 hover:bg-emerald-100 text-emerald-800 border border-emerald-400 rounded-xl text-[11px] font-black flex items-center gap-1 cursor-pointer transition whitespace-nowrap" title="Enviar qualquer arquivo (imagem, PDF, STL, CDR)">
                  <span>📎</span><span id="calc3d-upload-label">Arquivo</span>
                  <input type="file" id="calc3d-layout-upload" accept="image/*,.pdf,.stl,.obj,.3mf,.cdr,.ai,.svg,.zip" onchange="grafsis3D.handleStandaloneLayoutUpload(this, 'file')" class="hidden">
                </label>
                <label class="px-2.5 py-2 bg-teal-50 hover:bg-teal-100 text-teal-800 border border-teal-400 rounded-xl text-[11px] font-black flex items-center gap-1 cursor-pointer transition whitespace-nowrap" title="Escolher foto da galeria">
                  <span>🖼️</span><span>Galeria</span>
                  <input type="file" id="calc3d-layout-gallery" accept="image/*" onchange="grafsis3D.handleStandaloneLayoutUpload(this, 'image')" class="hidden">
                </label>
                <label class="px-2.5 py-2 bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-400 rounded-xl text-[11px] font-black flex items-center gap-1 cursor-pointer transition whitespace-nowrap" title="Tirar foto direto pela câmera">
                  <span>📷</span><span>Câmera</span>
                  <input type="file" id="calc3d-layout-camera" accept="image/*" capture="environment" onchange="grafsis3D.handleStandaloneLayoutUpload(this, 'image')" class="hidden">
                </label>
                <button type="button" onclick="grafsis3D.promptStandaloneDriveLink()" class="px-2.5 py-2 bg-blue-50 hover:bg-blue-100 text-blue-800 border border-blue-400 rounded-xl text-[11px] font-black flex items-center gap-1 cursor-pointer transition whitespace-nowrap" title="Vincular link de pasta ou arquivo no Google Drive">
                  <span>🔗</span><span>Drive</span>
                </button>
              </div>
            </div>
            <!-- Preview compacto do layout enviado -->
            <div id="calc3d-layout-preview" class="hidden mt-2 p-2 bg-emerald-50/70 border border-emerald-200 rounded-xl flex items-center justify-between gap-2">
              <div class="flex items-center gap-2.5 min-w-0">
                <img id="calc3d-layout-thumb" src="" class="w-11 h-11 rounded-lg object-cover border border-emerald-400 shadow-xs shrink-0 cursor-pointer" onclick="window.open(this.src, '_blank')" title="Clique para ampliar o layout">
                <div id="calc3d-layout-icon" class="hidden w-11 h-11 rounded-lg bg-blue-100 text-blue-700 border border-blue-300 flex items-center justify-center text-lg shrink-0">🔗</div>
                <div class="min-w-0">
                  <div class="text-xs font-black text-emerald-900 truncate" id="calc3d-layout-filename">Layout anexado</div>
                  <div class="text-[10px] text-emerald-700 font-medium" id="calc3d-layout-sub">Será incluído no Pedido PDF, O.S. e salvo na base de dados</div>
                </div>
              </div>
              <button type="button" onclick="grafsis3D.clearStandaloneLayout()" class="px-2.5 py-1 bg-white hover:bg-rose-50 text-rose-600 border border-rose-200 rounded-lg text-[11px] font-bold cursor-pointer shrink-0">Remover</button>
            </div>
          </div>

          <!-- Painel de Resultado Dinâmico -->
          <div id="calc3d-result-box" class="p-4 bg-gradient-to-r from-violet-950 via-indigo-950 to-slate-900 text-white rounded-2xl shadow-lg space-y-3"></div>

          <!-- Aviso de Sucesso pós-geração do Pedido (O.S. + Protocolo de Entrega + Abrir Pedido) -->
          <div id="calc3d-order-created-bar" class="hidden p-3 bg-emerald-50 dark:bg-emerald-950/40 border-2 border-emerald-400 rounded-xl space-y-2"></div>

          <!-- Rodapé: WhatsApp | Valor c/ Desconto + % máx 50% (Amarelo) | Gerar Pedido + PDF (Vermelho) | Fechar -->
          <div class="flex flex-wrap items-center justify-between gap-2.5 pt-2 border-t border-slate-100 dark:border-slate-800">
            <button type="button" onclick="grafsis3D.copyQuoteToClipboard()" class="px-3.5 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-black shadow flex items-center gap-1.5 cursor-pointer shrink-0">
              📋 Copiar Orçamento p/ WhatsApp
            </button>

            <!-- Marcação Amarela: Valor com Desconto (digitável) + % descontado (máx. 50%) -->
            <div class="flex items-center gap-1.5 bg-amber-50 dark:bg-amber-950/40 border-2 border-amber-400 rounded-xl px-2.5 py-1.5 shadow-xs" title="Digite o valor final com desconto (máximo permitido: 50% de desconto)">
              <div class="flex flex-col">
                <label for="calc3d-discounted-price" class="text-[9px] font-black uppercase text-amber-900 dark:text-amber-300 leading-none mb-0.5">Valor c/ Desconto (R$)</label>
                <input type="number" id="calc3d-discounted-price" min="0" step="0.01" placeholder="Opcional" oninput="grafsis3D.updateStandaloneCalc()" class="w-28 px-2 py-1 border border-amber-300 rounded-lg text-xs font-mono font-black text-slate-900 bg-white focus:ring-2 focus:ring-amber-500 focus:outline-none">
              </div>
              <div id="calc3d-discount-pct-badge" class="px-2 py-1 rounded-lg bg-amber-200/80 text-amber-950 font-mono font-black text-[11px] whitespace-nowrap">
                0,0%
              </div>
            </div>

            <!-- Marcação Vermelha: Gerar Pedido Oficial + PDF Completo -->
            <div class="flex items-center gap-2">
              <button type="button" id="calc3d-btn-generate-order" onclick="grafsis3D.generateOrderAndPdf()" class="px-4 py-2.5 bg-blue-600 hover:bg-blue-700 active:scale-95 text-white rounded-xl text-xs font-black shadow-md shadow-blue-600/25 flex items-center gap-1.5 cursor-pointer whitespace-nowrap" title="Registra o Pedido no sistema (com O.S. e Protocolo de Entrega liberados) e gera o PDF completo">
                <span>📄</span>
                <span>Gerar Pedido + PDF</span>
              </button>
              <button type="button" onclick="document.getElementById('${modalId}').remove()" class="px-4 py-2.5 bg-slate-200 hover:bg-slate-300 text-slate-800 rounded-xl text-xs font-bold cursor-pointer">Fechar</button>
            </div>
          </div>
          <div id="calc3d-discount-error" class="hidden text-xs font-bold text-rose-700 bg-rose-50 border border-rose-300 rounded-xl px-3 py-2"></div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', modalHtml);
    this.updateStandaloneCalc();
  },

  handleStandaloneLayoutUpload(input, sourceType = 'file') {
    const file = input && input.files && input.files[0];
    if (!file) return;
    const isImage = (file.type || '').startsWith('image/');
    const reader = new FileReader();
    reader.onload = (ev) => {
      const rawDataUrl = ev.target.result;
      const finalize = (dataUrl, type) => {
        this._standaloneLayoutDataUrl = dataUrl;
        this._standaloneLayoutName = file.name || 'layout-3d.jpg';
        this._standaloneLayoutType = type;
        const prev = document.getElementById('calc3d-layout-preview');
        const thumb = document.getElementById('calc3d-layout-thumb');
        const icon = document.getElementById('calc3d-layout-icon');
        const fname = document.getElementById('calc3d-layout-filename');
        const lbl = document.getElementById('calc3d-upload-label');
        if (type === 'image') {
          if (thumb) { thumb.src = dataUrl; thumb.classList.remove('hidden'); }
          if (icon) icon.classList.add('hidden');
        } else {
          if (thumb) thumb.classList.add('hidden');
          if (icon) { icon.textContent = '📎'; icon.classList.remove('hidden'); }
        }
        if (fname) fname.textContent = `Layout: ${this._standaloneLayoutName}`;
        if (prev) prev.classList.remove('hidden');
        if (lbl) lbl.textContent = 'Anexo OK ✓';
      };

      if (!isImage) {
        finalize(rawDataUrl, 'file');
        return;
      }

      // Compacta via Canvas para manter leve no banco Supabase / localStorage
      const img = new Image();
      img.onload = () => {
        try {
          const maxDim = 900;
          let w = img.width, h = img.height;
          if (w > maxDim || h > maxDim) {
            const ratio = Math.min(maxDim / w, maxDim / h);
            w = Math.round(w * ratio);
            h = Math.round(h * ratio);
          }
          const canvas = document.createElement('canvas');
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext('2d');
          ctx.drawImage(img, 0, 0, w, h);
          finalize(canvas.toDataURL('image/jpeg', 0.80), 'image');
        } catch (err) {
          finalize(rawDataUrl, 'image');
        }
      };
      img.onerror = () => finalize(rawDataUrl, 'file');
      img.src = rawDataUrl;
    };
    reader.readAsDataURL(file);
  },

  promptStandaloneDriveLink() {
    const url = window.prompt('Cole o link do Google Drive (pasta ou arquivo de layout 3D):', 'https://drive.google.com/');
    if (!url || !url.trim()) return;
    const clean = url.trim();
    if (!/^https?:\/\//i.test(clean)) {
      if (window.grafsisAlert) window.grafsisAlert('Informe uma URL válida iniciando com http:// ou https://', 'GRAFSIS - Google Drive');
      return;
    }
    this._standaloneLayoutDataUrl = clean;
    this._standaloneLayoutName = 'Repositório Google Drive';
    this._standaloneLayoutType = 'drive';
    const prev = document.getElementById('calc3d-layout-preview');
    const thumb = document.getElementById('calc3d-layout-thumb');
    const icon = document.getElementById('calc3d-layout-icon');
    const fname = document.getElementById('calc3d-layout-filename');
    const lbl = document.getElementById('calc3d-upload-label');
    if (thumb) thumb.classList.add('hidden');
    if (icon) { icon.textContent = '🔗'; icon.classList.remove('hidden'); }
    if (fname) fname.textContent = `Drive: ${clean}`;
    if (prev) prev.classList.remove('hidden');
    if (lbl) lbl.textContent = 'Drive OK ✓';
  },

  clearStandaloneLayout() {
    this._standaloneLayoutDataUrl = '';
    this._standaloneLayoutName = '';
    this._standaloneLayoutType = '';
    ['calc3d-layout-upload', 'calc3d-layout-gallery', 'calc3d-layout-camera'].forEach(id => {
      const inp = document.getElementById(id);
      if (inp) inp.value = '';
    });
    document.getElementById('calc3d-layout-preview')?.classList.add('hidden');
    const lbl = document.getElementById('calc3d-upload-label');
    if (lbl) lbl.textContent = 'Arquivo';
  },

  updateStandaloneCalc() {
    const res = this.calculate({
      material: document.getElementById('calc3d-material')?.value || 'PLA',
      gramas: document.getElementById('calc3d-gramas')?.value || 0,
      horas: document.getElementById('calc3d-horas')?.value || 0,
      minutos: document.getElementById('calc3d-minutos')?.value || 0,
      coresQtd: document.getElementById('calc3d-cores')?.value || 1,
      coresNomes: document.getElementById('calc3d-desc')?.value || '',
      qualidade: document.getElementById('calc3d-qualidade')?.value || 'padrao',
      markupPercent: document.getElementById('calc3d-markup')?.value
    });
    const qty = Math.max(1, parseInt(document.getElementById('calc3d-qty')?.value, 10) || 1);
    const totalSale = Math.round((res.unitPrice * qty) * 100) / 100;
    const totalCostQty = res.totalCost * qty;
    const fmt = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    // Cálculo e validação estrita do Desconto (máximo 50%)
    const discRaw = document.getElementById('calc3d-discounted-price')?.value;
    const hasCustomPrice = discRaw !== undefined && String(discRaw).trim() !== '' && !isNaN(parseFloat(discRaw));
    let finalSale = totalSale;
    let discountAmount = 0;
    let discountPct = 0;
    let discountInvalid = false;

    if (hasCustomPrice && totalSale > 0) {
      const typedVal = Math.max(0, parseFloat(discRaw));
      if (typedVal < totalSale) {
        discountAmount = Math.round((totalSale - typedVal) * 100) / 100;
        discountPct = (discountAmount / totalSale) * 100;
        if (discountPct > 50.0001) {
          discountInvalid = true;
        }
        finalSale = typedVal;
      } else {
        // Valor digitado igual ou maior que o sugerido (sem desconto)
        finalSale = typedVal;
        discountAmount = 0;
        discountPct = 0;
      }
    }

    const minAllowed = Math.round((totalSale * 0.5) * 100) / 100;
    const totalProfit = finalSale - totalCostQty;

    const pctBadge = document.getElementById('calc3d-discount-pct-badge');
    const errEl = document.getElementById('calc3d-discount-error');
    const genBtn = document.getElementById('calc3d-btn-generate-order');

    if (pctBadge) {
      if (discountInvalid) {
        pctBadge.className = 'px-2 py-1 rounded-lg bg-rose-600 text-white font-mono font-black text-[11px] whitespace-nowrap animate-pulse';
        pctBadge.textContent = `-${discountPct.toFixed(1).replace('.', ',')}% (MÁX 50%)`;
      } else if (discountPct > 0) {
        pctBadge.className = 'px-2 py-1 rounded-lg bg-emerald-600 text-white font-mono font-black text-[11px] whitespace-nowrap';
        pctBadge.textContent = `-${discountPct.toFixed(1).replace('.', ',')}%`;
      } else {
        pctBadge.className = 'px-2 py-1 rounded-lg bg-amber-200/80 text-amber-950 font-mono font-black text-[11px] whitespace-nowrap';
        pctBadge.textContent = '0,0%';
      }
    }

    if (errEl) {
      if (discountInvalid) {
        errEl.classList.remove('hidden');
        errEl.innerHTML = `⚠️ <strong>Desconto acima do limite!</strong> O desconto máximo permitido é de <strong>50%</strong>. Para este orçamento (R$ ${fmt(totalSale)}), o valor mínimo com desconto é <strong>R$ ${fmt(minAllowed)}</strong>.`;
      } else {
        errEl.classList.add('hidden');
        errEl.innerHTML = '';
      }
    }

    if (genBtn) {
      genBtn.disabled = discountInvalid;
      genBtn.className = discountInvalid
        ? 'px-4 py-2.5 bg-slate-400 text-white rounded-xl text-xs font-black flex items-center gap-1.5 cursor-not-allowed whitespace-nowrap opacity-70'
        : 'px-4 py-2.5 bg-blue-600 hover:bg-blue-700 active:scale-95 text-white rounded-xl text-xs font-black shadow-md shadow-blue-600/25 flex items-center gap-1.5 cursor-pointer whitespace-nowrap';
    }

    const box = document.getElementById('calc3d-result-box');
    if (box) {
      box.innerHTML = `
        <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
          <div class="bg-white/10 rounded-xl p-2.5">
            <span class="text-[10px] uppercase text-violet-200 block">Filamento + Perda</span>
            <strong class="text-sm font-mono">R$ ${fmt(res.filamentCost)}</strong>
          </div>
          <div class="bg-white/10 rounded-xl p-2.5">
            <span class="text-[10px] uppercase text-violet-200 block">Máquina / Energia</span>
            <strong class="text-sm font-mono">R$ ${fmt(res.machineCost)}</strong>
          </div>
          <div class="bg-white/10 rounded-xl p-2.5">
            <span class="text-[10px] uppercase text-amber-200 block">Custo Total (un)</span>
            <strong class="text-sm font-mono text-amber-300">R$ ${fmt(res.totalCost)}</strong>
          </div>
          <div class="${totalProfit >= 0 ? 'bg-emerald-500/20 border-emerald-400/40' : 'bg-rose-500/25 border-rose-400/50'} border rounded-xl p-2.5">
            <span class="text-[10px] uppercase ${totalProfit >= 0 ? 'text-emerald-200' : 'text-rose-200'} block">Lucro (${qty}x)</span>
            <strong class="text-sm font-mono ${totalProfit >= 0 ? 'text-emerald-300' : 'text-rose-300'}">R$ ${fmt(totalProfit)}</strong>
          </div>
        </div>
        <div class="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-white/15">
          <div class="text-xs text-slate-300">
            <div><strong>Resumo Técnico:</strong> ${res.summaryText}</div>
            <div>Valor Unitário: <strong class="text-white font-mono">R$ ${fmt(res.unitPrice)}</strong> &bull; Quantidade: <strong>${qty} un</strong></div>
          </div>
          <div class="text-right">
            ${discountAmount > 0 ? `
              <div class="text-[11px] text-slate-400 line-through font-mono">De R$ ${fmt(totalSale)}</div>
              <span class="text-[10px] uppercase ${discountInvalid ? 'text-rose-300' : 'text-amber-300'} block font-bold">
                Total c/ Desconto (-${discountPct.toFixed(1).replace('.', ',')}%)
              </span>
              <span class="text-2xl font-black font-mono ${discountInvalid ? 'text-rose-300' : 'text-amber-300'}">R$ ${fmt(finalSale)}</span>
            ` : `
              <span class="text-[10px] uppercase text-sky-300 block font-bold">Total Sugerido de Venda</span>
              <span class="text-2xl font-black font-mono text-sky-300">R$ ${fmt(finalSale)}</span>
            `}
          </div>
        </div>
      `;
    }

    this._lastStandaloneResult = {
      ...res,
      qty,
      totalSale,
      finalSale,
      discountAmount,
      discountPct,
      discountInvalid,
      minAllowed
    };
  },

  copyQuoteToClipboard() {
    const r = this._lastStandaloneResult;
    if (!r) return;
    if (r.discountInvalid) {
      const fmtErr = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      if (window.grafsisAlert) {
        window.grafsisAlert(`Desconto não pode ser maior que 50%.\nValor mínimo permitido: R$ ${fmtErr(r.minAllowed)}.`, 'GRAFSIS - Desconto Inválido');
      }
      return;
    }
    const fmt = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const desc = document.getElementById('calc3d-desc')?.value?.trim() || 'Peça Impressão 3D';
    const prazo = document.getElementById('calc3d-prazo')?.value;
    const prazoFmt = prazo ? prazo.split('-').reverse().join('/') : 'A Combinar';
    const cond = document.getElementById('calc3d-condicoes')?.value || 'A Combinar';

    let text = `🧊 *Orçamento de Impressão 3D - GRAFSIS*\n` +
      `• *Peça:* ${desc}\n` +
      `• *Material:* ${r.materialLabel}\n` +
      `• *Qualidade:* ${r.qualidadeLabel}\n` +
      `• *Cores:* ${r.coresQtd} ${r.coresQtd === 1 ? 'Cor' : 'Cores'}\n` +
      `• *Peso / Tempo Est.:* ${r.gramas}g / ${r.timeStr}\n` +
      `• *Quantidade:* ${r.qty} un\n` +
      `• *Prazo de Entrega:* ${prazoFmt}\n` +
      `• *Condições:* ${cond}\n` +
      `• *Subtotal:* R$ ${fmt(r.totalSale)}\n`;
    if (r.discountAmount > 0) {
      text += `• *Desconto (${r.discountPct.toFixed(1).replace('.', ',')}%):* -R$ ${fmt(r.discountAmount)}\n`;
    }
    text += `• *Valor Final:* *R$ ${fmt(r.finalSale)}*`;

    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(() => {
        if (window.grafsisAlert) window.grafsisAlert('✅ Orçamento 3D copiado! Cole direto no WhatsApp do cliente.', 'GRAFSIS - Impressão 3D');
      });
    } else {
      window.prompt('Copie o orçamento abaixo:', text);
    }
  },

  async generateOrderAndPdf() {
    const r = this._lastStandaloneResult;
    if (!r) return;
    const fmt = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    if (r.discountInvalid || r.discountPct > 50.0001) {
      if (window.grafsisAlert) {
        window.grafsisAlert(`❌ Operação bloqueada!\n\nO desconto informado (${r.discountPct.toFixed(1).replace('.', ',')}%) ultrapassa o limite máximo permitido de 50%.\n\nValor mínimo com desconto: R$ ${fmt(r.minAllowed)}`, 'GRAFSIS - Limite de Desconto');
      } else {
        alert(`O desconto não pode ser maior que 50%. Valor mínimo: R$ ${fmt(r.minAllowed)}`);
      }
      return;
    }

    if (r.finalSale <= 0) {
      if (window.grafsisAlert) window.grafsisAlert('Informe os gramas de filamento e o tempo de impressão para calcular o valor antes de gerar o pedido.', 'GRAFSIS - Impressão 3D');
      return;
    }

    const clientId = document.getElementById('calc3d-cliente')?.value || '';
    const clients = window.store?.getClients ? window.store.getClients() : [];
    const client = clients.find(c => String(c.id) === String(clientId)) || null;
    const clientName = client ? client.nome : 'Consumidor Final';
    const clientTel = client ? (client.telefone_whatsapp || client.telefone || '') : '';
    const clientCpf = client ? (client.cpf_cnpj || '') : '';

    const prazoDate = document.getElementById('calc3d-prazo')?.value || new Date(Date.now() + 3 * 86400000).toISOString().split('T')[0];
    const diffDays = Math.max(0, Math.round((new Date(prazoDate + 'T12:00:00') - new Date()) / 86400000));
    const condicoes = document.getElementById('calc3d-condicoes')?.value || '50% Entrada + 50% na Entrega';
    const descUser = document.getElementById('calc3d-desc')?.value?.trim() || 'Peça Impressão 3D Personalizada';
    const fullDesc = `${descUser} | ${r.summaryText}`;

    const currentUser = (window.authModule && window.authModule.getCurrentUser ? window.authModule.getCurrentUser() : null) || {};
    const operatorName = currentUser.nome || currentUser.operador || currentUser.login || 'Operador';

    const orderNumber = (window.salesModule && typeof window.salesModule.getNextOrderId === 'function')
      ? window.salesModule.getNextOrderId()
      : String(Math.floor(100000 + Math.random() * 900000));

    const itemCode = `${orderNumber}01`;
    const matName = r.material === 'TPU' ? 'TPU/PTU' : r.material;
    const layoutUrl = this._standaloneLayoutDataUrl || '';

    const subtotalToStore = r.discountAmount > 0 ? r.totalSale : r.finalSale;
    const unitToStore = r.discountAmount > 0 ? r.unitPrice : (r.finalSale / r.qty);

    const itemObj = {
      item_id: itemCode,
      produto_id: 'impressao-3d',
      produto_nome: `Impressão 3D (${matName})`,
      descricao: fullDesc,
      tipo_calculo: '3d',
      largura_x: 0,
      comprimento_y: 0,
      quantidade: r.qty,
      preco_base: Number(unitToStore.toFixed(2)),
      preco_unitario: Number(unitToStore.toFixed(2)),
      area_m2: 0,
      valor_total: Number(subtotalToStore.toFixed(2)),
      arte_url: layoutUrl,
      liberado_os: true,
      specs3d: r.specs3d
    };

    const obsPagto = r.discountAmount > 0
      ? `Condições: ${condicoes} | Desconto aplicado: ${r.discountPct.toFixed(1).replace('.', ',')}% (-R$ ${fmt(r.discountAmount)})`
      : `Condições: ${condicoes}`;

    const nowIso = new Date().toISOString();
    const orderData = {
      numero: orderNumber,
      cliente_id: client ? client.id : '',
      cliente_nome: clientName,
      cliente_telefone: clientTel,
      cliente_cpf: clientCpf,
      tipo_operacao: 'venda',
      tipo: 'venda',
      vendedor: operatorName,
      operador_nome: operatorName,
      status_fase: 'liberado',
      registrado: true,
      status_registro: 'registrado',
      previsao_entrega: prazoDate,
      dias_entrega: diffDays,
      validade_proposta_dias: 10,
      percentual_operacao: 100,
      data_aceite: nowIso.slice(0, 10),
      autorizo_producao: operatorName,
      conferencia_arte: layoutUrl ? 'Layout 3D anexado' : 'Sem anexo gráfico',
      foto_arte_url: layoutUrl,
      observacoes: `Pedido gerado via Calculadora 3D GRAFSIS. ${obsPagto}`,
      forma_pagamento: condicoes,
      obs_pagto: obsPagto,
      valor_entrada: 0,
      valor_recebido: 0,
      status_pagamento: 'pendente',
      valor_total: Number(subtotalToStore.toFixed(2)),
      desconto: Number(r.discountAmount.toFixed(2)),
      valor_final: Number(r.finalSale.toFixed(2)),
      itens: [itemObj],
      repositorio_arquivos: layoutUrl ? [{
        id: 'lay-' + Date.now(),
        tipo: this._standaloneLayoutType === 'drive' ? 'drive' : (this._standaloneLayoutType === 'file' ? 'arquivo' : 'foto'),
        titulo: this._standaloneLayoutName || 'Layout 3D',
        dataOrUrl: layoutUrl,
        autor: operatorName,
        createdAt: nowIso
      }] : [],
      anexos_repo: layoutUrl ? [{
        id: 'lay-' + Date.now(),
        tipo: this._standaloneLayoutType === 'drive' ? 'drive' : (this._standaloneLayoutType === 'file' ? 'arquivo' : 'foto'),
        titulo: this._standaloneLayoutName || 'Layout 3D',
        dataOrUrl: layoutUrl,
        autor: operatorName,
        createdAt: nowIso
      }] : [],
      historico: [{
        fase: 'liberado',
        data: nowIso,
        usuario: operatorName
      }]
    };

    let savedOrder = orderData;
    try {
      if (window.store && typeof window.store.saveOrder === 'function') {
        savedOrder = await window.store.saveOrder(orderData);
      }
    } catch (err) {
      console.error('[GRAFSIS 3D] Erro ao salvar pedido:', err);
      if (window.grafsisAlert) window.grafsisAlert('Erro ao gravar pedido no banco: ' + (err.message || err), 'GRAFSIS');
      return;
    }

    this._lastCreatedOrder = savedOrder;

    // Atualiza a aba aberta ao fundo (Vendas / Mural / Dashboard)
    if (window.app && window.app.currentTab) {
      if (window.app.currentTab === 'sales' && window.salesModule && !window.salesModule.isFormOpen) window.salesModule.render();
      else if (window.app.currentTab === 'production' && window.productionModule) window.productionModule.render();
      else if (window.app.currentTab === 'dashboard' && window.app.renderDashboard) window.app.renderDashboard();
    }

    // Exibe barra de ações do pedido recém-criado (O.S. + Protocolo de Entrega + Abrir Pedido + Reimprimir PDF)
    const bar = document.getElementById('calc3d-order-created-bar');
    if (bar) {
      bar.classList.remove('hidden');
      bar.innerHTML = `
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="text-xs font-black text-emerald-900 dark:text-emerald-200">
            ✅ Pedido <span class="font-mono text-blue-700 dark:text-sky-300">#${savedOrder.numero}</span> gravado com sucesso e liberado para O.S. & Protocolo de Entrega!
          </div>
          <div class="flex flex-wrap gap-1.5">
            <button type="button" onclick="grafsis3D.printFull3DOrderPdf(grafsis3D._lastCreatedOrder)" class="px-2.5 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-[11px] font-bold cursor-pointer">📄 Pedido PDF</button>
            <button type="button" onclick="window.grafsisReports && grafsisReports.printOrderOsPerItemA4('${savedOrder.id}')" class="px-2.5 py-1.5 bg-orange-600 hover:bg-orange-700 text-white rounded-lg text-[11px] font-bold cursor-pointer">🖨️ O.S. 1 A4</button>
            <button type="button" onclick="window.salesModule && salesModule.openProtocolModal('${savedOrder.id}')" class="px-2.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-[11px] font-bold cursor-pointer">📦 Protocolo Entrega</button>
            <button type="button" onclick="document.getElementById('calc3d-modal')?.remove(); window.salesModule && salesModule.openModal({ orderId: '${savedOrder.id}' })" class="px-2.5 py-1.5 bg-slate-800 hover:bg-slate-900 text-white rounded-lg text-[11px] font-bold cursor-pointer">📂 Abrir Pedido</button>
            <button type="button" onclick="grafsis3D.openStandaloneCalculatorModal()" class="px-2.5 py-1.5 bg-violet-600 hover:bg-violet-700 text-white rounded-lg text-[11px] font-bold cursor-pointer">➕ Novo Registro</button>
          </div>
        </div>
      `;
    }

    // Gera e abre imediatamente o Pedido PDF Completo em A4
    this.printFull3DOrderPdf(savedOrder, r);

    // Sempre inicia um NOVO REGISTRO em branco após gravar o pedido
    this.resetStandaloneForm();
  },

  resetStandaloneForm() {
    const cfg = this.getConfig();
    const setVal = (id, v) => { const el = document.getElementById(id); if (el) el.value = v; };
    const firstMaterial = Object.keys(cfg.materials || {})[0] || 'PLA';
    setVal('calc3d-material', firstMaterial);
    setVal('calc3d-qualidade', 'padrao');
    setVal('calc3d-gramas', '');
    setVal('calc3d-horas', '');
    setVal('calc3d-minutos', '');
    const cores = document.getElementById('calc3d-cores');
    if (cores) cores.selectedIndex = 0;
    setVal('calc3d-qty', '1');
    setVal('calc3d-markup', cfg.defaultMarkupPercent);
    setVal('calc3d-cliente', '');
    setVal('calc3d-prazo', new Date(Date.now() + 3 * 86400000).toISOString().split('T')[0]);
    setVal('calc3d-condicoes', '50% Entrada + 50% na Entrega');
    setVal('calc3d-desc', '');
    setVal('calc3d-discounted-price', '');
    this.clearStandaloneLayout();
    this.updateStandaloneCalc();
  },

  printFull3DOrderPdf(order, calcResult = null) {
    if (!order) return;
    const esc = s => (window.grafsisReports ? window.grafsisReports._esc(s) : String(s ?? ''));
    const fmt = v => Number(v || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const company = window.grafsisReports ? window.grafsisReports.getCompanyHeader() : { name: 'GRAFSIS', razao: 'GRAFSIS', logo: '', phone: '', cnpj: '' };
    const tenant = (window.store && window.store.getActiveTenant ? window.store.getActiveTenant() : null) || {};
    const companyAddr = window.formatCleanAddress ? window.formatCleanAddress(tenant) : (tenant.endereco || '');

    const clients = window.store?.getClients ? window.store.getClients() : [];
    const client = clients.find(c => String(c.id) === String(order.cliente_id)) || null;
    const clientAddr = client && window.formatCleanAddress ? window.formatCleanAddress(client) : (client?.endereco || '');
    const clientPhone = order.cliente_telefone || client?.telefone_whatsapp || client?.telefone || '-';
    const clientDoc = order.cliente_cpf || client?.cpf_cnpj || '-';

    const it = (order.itens && order.itens[0]) || {};
    const s = it.specs3d || (calcResult && calcResult.specs3d) || {};
    const subtotal = Number(order.valor_total || 0);
    const desconto = Number(order.desconto || 0);
    const totalFinal = Number(order.valor_final || subtotal);
    const descPct = subtotal > 0 && desconto > 0 ? ((desconto / subtotal) * 100) : 0;
    const dataEmissao = window.grafsisReports ? window.grafsisReports._fmtDate(order.created_at || new Date().toISOString()) : new Date().toLocaleDateString('pt-BR');
    const prazoFmt = window.grafsisReports ? window.grafsisReports._fmtDate(order.previsao_entrega) : (order.previsao_entrega || 'A Combinar');
    const condicoes = order.forma_pagamento || 'A Combinar';
    const layoutImg = it.arte_url || order.foto_arte_url || '';

    const logoHtml = company.logo
      ? `<img src="${esc(company.logo)}" style="max-height:58px;max-width:160px;object-fit:contain;" alt="Logo">`
      : '';

    const bodyHtml = `
      <div class="os-a4-page">
        <div>
          <!-- 1. Cabeçalho da Empresa + Número do Pedido -->
          <div class="os-header">
            <div style="display:flex;align-items:center;gap:14px;">
              ${logoHtml}
              <div>
                <div style="font-size:18px;font-weight:900;color:#0f172a;">${esc(company.razao || company.name)}</div>
                ${company.cnpj ? `<div style="font-size:11px;color:#475569;">CNPJ: ${esc(company.cnpj)}</div>` : ''}
                ${companyAddr ? `<div style="font-size:11px;color:#64748b;">${esc(companyAddr)}</div>` : ''}
                ${company.phone ? `<div style="font-size:11px;color:#475569;font-weight:700;">WhatsApp / Tel: ${esc(company.phone)}</div>` : ''}
              </div>
            </div>
            <div style="text-align:right;">
              <div style="font-size:11px;font-weight:800;text-transform:uppercase;color:#6d28d9;letter-spacing:0.6px;">Pedido Comercial &bull; Impressão 3D</div>
              <div style="font-size:24px;font-weight:900;color:#1e40af;font-family:monospace;">#${esc(order.numero || '')}</div>
              <div style="font-size:11px;color:#64748b;">Emissão: <strong>${esc(dataEmissao)}</strong></div>
            </div>
          </div>

          <!-- 2. Dados Completos do Cliente + Prazo + Condições -->
          <div style="display:grid;grid-template-columns:1.4fr 1fr;gap:14px;margin-bottom:16px;">
            <div style="background:#f8fafc;border:1px solid #cbd5e1;border-radius:10px;padding:12px 14px;">
              <div style="font-size:10px;font-weight:800;text-transform:uppercase;color:#1e40af;margin-bottom:4px;">Dados do Cliente</div>
              <div style="font-size:15px;font-weight:800;color:#0f172a;">${esc(order.cliente_nome || 'Consumidor Final')}</div>
              <div style="font-size:12px;color:#475569;margin-top:3px;"><strong>CPF/CNPJ:</strong> ${esc(clientDoc)} &nbsp;|&nbsp; <strong>Contato:</strong> ${esc(clientPhone)}</div>
              ${clientAddr ? `<div style="font-size:11px;color:#64748b;margin-top:2px;"><strong>Endereço:</strong> ${esc(clientAddr)}</div>` : ''}
            </div>
            <div style="background:#f0f9ff;border:1.5px solid #38bdf8;border-radius:10px;padding:12px 14px;">
              <div style="font-size:10px;font-weight:800;text-transform:uppercase;color:#0369a1;margin-bottom:4px;">Prazo & Condições</div>
              <div style="font-size:13px;color:#0f172a;"><strong>Prazo de Entrega:</strong> <span style="color:#b91c1c;font-weight:800;">${esc(prazoFmt)}</span></div>
              <div style="font-size:12px;color:#0f172a;margin-top:4px;"><strong>Pagamento:</strong> ${esc(condicoes)}</div>
              <div style="font-size:11px;color:#475569;margin-top:4px;"><strong>Atendente / Autorizado:</strong> ${esc(order.autorizo_producao || order.vendedor || 'Operador')}</div>
            </div>
          </div>

          <!-- 3. Layout Anexado + Especificação Técnica 3D -->
          <div style="display:flex;gap:18px;align-items:flex-start;margin-bottom:16px;">
            <div style="flex:0 0 210px;">
              ${layoutImg
                ? `<img src="${esc(layoutImg)}" style="width:100%;max-height:240px;object-fit:contain;border:1.5px solid #cbd5e1;border-radius:10px;padding:6px;background:#fff;" alt="Layout 3D">`
                : `<div style="padding:60px 14px;text-align:center;border:2px dashed #cbd5e1;border-radius:10px;color:#94a3b8;font-size:12px;font-weight:600;">Layout 3D<br>Sem imagem anexada</div>`
              }
              <div style="text-align:center;font-size:10px;font-family:monospace;color:#64748b;margin-top:4px;">ITEM #${esc(it.item_id || '')}</div>
            </div>
            <div style="flex:1;">
              <table class="mgmt-table" style="margin-top:0;">
                <thead>
                  <tr>
                    <th>Item / Especificação Impressão 3D</th>
                    <th style="text-align:center;">Qtd</th>
                    <th style="text-align:right;">Unitário</th>
                    <th style="text-align:right;">Subtotal</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td>
                      <strong style="font-size:13px;color:#0f172a;">${esc(it.produto_nome || 'Impressão 3D')}</strong>
                      <div style="font-size:11px;color:#334155;margin-top:3px;">${esc(it.descricao || '')}</div>
                      <div style="margin-top:6px;display:flex;flex-wrap:wrap;gap:6px;font-size:10px;">
                        <span style="background:#f3e8ff;color:#6b21a8;padding:2px 6px;border-radius:4px;font-weight:700;">Material: ${esc(s.material === 'TPU' ? 'TPU/PTU' : (s.material || 'PLA'))}</span>
                        <span style="background:#e0f2fe;color:#0369a1;padding:2px 6px;border-radius:4px;font-weight:700;">Filamento: ${esc(s.gramas || 0)}g/un</span>
                        <span style="background:#fef3c7;color:#92400e;padding:2px 6px;border-radius:4px;font-weight:700;">Tempo: ${esc(s.timeStr || '-')}</span>
                        <span style="background:#dcfce7;color:#166534;padding:2px 6px;border-radius:4px;font-weight:700;">Cores: ${esc(s.coresQtd || 1)}</span>
                        <span style="background:#f1f5f9;color:#334155;padding:2px 6px;border-radius:4px;font-weight:700;">Camada: ${esc(s.qualidadeLabel || 'Padrão')}</span>
                      </div>
                    </td>
                    <td style="text-align:center;font-weight:800;font-size:13px;">${Number(it.quantidade || 1)}</td>
                    <td style="text-align:right;font-family:monospace;">R$ ${fmt(it.preco_unitario)}</td>
                    <td style="text-align:right;font-family:monospace;font-weight:800;">R$ ${fmt(subtotal)}</td>
                  </tr>
                </tbody>
              </table>

              <!-- Totais e Desconto -->
              <div style="margin-top:12px;margin-left:auto;max-width:300px;background:#f8fafc;border:1.5px solid #cbd5e1;border-radius:10px;padding:10px 14px;font-size:13px;">
                <div style="display:flex;justify-content:space-between;margin-bottom:4px;">
                  <span style="color:#475569;">Subtotal:</span>
                  <strong style="font-family:monospace;">R$ ${fmt(subtotal)}</strong>
                </div>
                ${desconto > 0 ? `
                  <div style="display:flex;justify-content:space-between;margin-bottom:4px;color:#b45309;">
                    <span>Desconto (${descPct.toFixed(1).replace('.', ',')}%):</span>
                    <strong style="font-family:monospace;">- R$ ${fmt(desconto)}</strong>
                  </div>
                ` : ''}
                <div style="display:flex;justify-content:space-between;border-top:2px solid #0f172a;padding-top:6px;margin-top:6px;font-size:16px;color:#15803d;">
                  <strong>TOTAL DO PEDIDO:</strong>
                  <strong style="font-family:monospace;">R$ ${fmt(totalFinal)}</strong>
                </div>
              </div>
            </div>
          </div>

          <!-- 4. Termos e Condições Gerais -->
          <div style="background:#fffbeb;border:1px solid #fcd34d;border-radius:10px;padding:10px 14px;font-size:11px;color:#78350f;line-height:1.5;">
            <strong>Condições Gerais & Aprovação:</strong><br>
            1. O prazo de entrega inicia-se após confirmação do pagamento/entrada e aprovação final do layout/arquivo 3D.<br>
            2. Peças impressas em 3D (FDM/Resina) possuem características naturais de camadas conforme a resolução contratada (${esc(s.qualidadeLabel || 'Padrão')}).<br>
            3. Pedido integrado ao controle de Ordem de Serviço (O.S.) e Protocolo de Entrega do sistema GRAFSIS.
          </div>
        </div>

        <!-- 5. Assinaturas -->
        <div class="os-footer">
          <div class="sign-row" style="padding-top:14px;">
            <div style="text-align:center;flex:1;">
              ______________________________________________<br>
              <strong>${esc(company.name)}</strong><br>
              <span style="font-size:10px;color:#64748b;">Autorizado por: ${esc(order.autorizo_producao || order.vendedor || 'Operador')}</span>
            </div>
            <div style="text-align:center;flex:1;">
              ______________________________________________<br>
              <strong>${esc(order.cliente_nome || 'Cliente')}</strong><br>
              <span style="font-size:10px;color:#64748b;">De acordo com layout, prazo e condições</span>
            </div>
          </div>
        </div>
      </div>
    `;

    const html = window.grafsisReports.wrapA4DocumentHtml(`Pedido 3D #${order.numero || ''}`, bodyHtml);
    if (window.salesModule && window.salesModule.openPrintDocument) {
      window.salesModule.openPrintDocument(html, `Pedido-3D-${order.numero || ''}`);
    }
  }
};

/* ==============================================================================
   CENTRAL DE RELATÓRIOS GERENCIAIS & O.S. 1 FOLHA A4 POR ITEM
   ============================================================================== */
window.grafsisReports = {
  _esc(str) {
    return window.escapeHtml ? window.escapeHtml(str) : String(str ?? '');
  },

  _fmtMoney(val) {
    return Number(val || 0).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  },

  _fmtNum(val, dec = 2) {
    return Number(val || 0).toLocaleString('pt-BR', { minimumFractionDigits: dec, maximumFractionDigits: dec });
  },

  _fmtDate(raw) {
    if (!raw) return 'A Combinar';
    const s = String(raw).trim();
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
      const [y, m, d] = s.split('-');
      return `${d}/${m}/${y}`;
    }
    const dt = new Date(s);
    return isNaN(dt.getTime()) ? s : dt.toLocaleDateString('pt-BR');
  },

  getCompanyHeader() {
    const tenant = (window.store && window.store.getActiveTenant ? window.store.getActiveTenant() : null) || {};
    const conf = (window.store && window.store.getSettings ? window.store.getSettings() : null) || {};
    const name = tenant.nome_fantasia || tenant.razao_social || conf.empresa_nome || 'GRAFSIS';
    const razao = tenant.razao_social || name;
    const logo = tenant.logo_url || conf.empresa_logo || '';
    const phone = tenant.celular_whatsapp || tenant.telefone_fixo || conf.empresa_telefone || '';
    const cnpj = tenant.cnpj || conf.empresa_cnpj || '';
    return { name, razao, logo, phone, cnpj };
  },

  getAuthorizationInfo(order = null) {
    const currentUser = (window.authModule && window.authModule.getCurrentUser ? window.authModule.getCurrentUser() : null) || {};
    const domAuth = document.getElementById('order-autorizo-producao')?.value?.trim();
    const autorizador =
      (order && (order.autorizo_producao || order.aprovado_por || order.autorizado_por || order.vendedor_nome || order.vendedor || order.operador_nome)) ||
      domAuth ||
      currentUser.nome ||
      currentUser.operador ||
      currentUser.login ||
      'Administrador';

    const domDataAceite = document.getElementById('order-data-aceite')?.value?.trim();
    const dataEmissao = (order && (order.created_at || order.data_criacao))
      ? this._fmtDate(order.created_at || order.data_criacao)
      : new Date().toLocaleDateString('pt-BR');

    const dataAutorizacao = (order && (order.data_aceite || order.data_aprovacao))
      ? this._fmtDate(order.data_aceite || order.data_aprovacao)
      : (domDataAceite ? this._fmtDate(domDataAceite) : new Date().toLocaleDateString('pt-BR'));

    const domPrazo = document.getElementById('previsao_entrega')?.value?.trim();
    const prazoRaw = (order && order.previsao_entrega) || domPrazo || '';
    const prazoEntrega = prazoRaw ? this._fmtDate(prazoRaw) : 'A Combinar';

    return { autorizador, dataEmissao, dataAutorizacao, prazoEntrega };
  },

  /* ---------------------------------------------------------------------------
     1. CONSTRUTOR DE 1 FOLHA A4 PARA CADA ITEM (CONFORME MARCAÇÕES DA IMAGEM 1)
     - Sem "Pedido:", somente o código do item
     - Cliente realocado logo abaixo do código do item
     - Cubagem m² do item ao lado das dimensões (marcação laranja)
     - Valores financeiros EXCLUÍDOS (riscos vermelhos)
     - Data + Prazo de Entrega + Quem Autorizou (marcação azul claro)
     --------------------------------------------------------------------------- */
  buildSingleItemOsPageHtml(it, ctx = {}, pageIndex = 0, totalPages = 1) {
    const company = this.getCompanyHeader();
    const itemCode = String(it.item_id || ctx.fallbackCode || '----').replace(/^#+/, '');
    const clientName = ctx.clientName || 'Consumidor Final';
    const dataEmissao = ctx.dataEmissao || new Date().toLocaleDateString('pt-BR');
    const prazoEntrega = ctx.prazoEntrega || 'A Combinar';
    const autorizador = ctx.autorizador || 'Operador';
    const dataAutorizacao = ctx.dataAutorizacao || dataEmissao;

    const isM2 = it.tipo_calculo === 'm2';
    const isLinear = it.tipo_calculo === 'linear';
    const is3D = it.tipo_calculo === '3d' || !!it.specs3d;
    const qty = Number(it.quantidade || 1);
    const w = Number(it.largura_x || 0);
    const h = Number(it.comprimento_y || 0);
    const unitArea = isM2 ? (Number(it.area_m2) || (w * h)) : (isLinear ? w : 0);
    const totalArea = unitArea * qty;

    const logoBlock = company.logo
      ? `<div style="display:flex;align-items:center;gap:12px;">
           <img src="${this._esc(company.logo)}" style="max-height:48px;max-width:150px;object-fit:contain;" alt="Logo">
           <div>
             <div style="font-size:16px;font-weight:800;color:#0f172a;line-height:1.15;">${this._esc(company.name)}</div>
             ${company.phone ? `<div style="font-size:11px;color:#64748b;">${this._esc(company.phone)}</div>` : ''}
           </div>
         </div>`
      : `<div style="font-size:20px;font-weight:800;color:#0f172a;">${this._esc(company.name)}</div>`;

    let dimensaoHtml = '';
    if (is3D && it.specs3d) {
      const s = it.specs3d;
      dimensaoHtml = `
        <span style="font-weight:700;color:#4c1d95;">Impressão 3D — ${this._esc(s.material === 'TPU' ? 'TPU / PTU' : s.material)}</span>
        <span class="cubagem-badge" style="background:#f3e8ff;color:#6b21a8;border-color:#c084fc;">
          ${this._esc(s.gramas)}g / un &bull; ${this._esc(s.timeStr)}
        </span>
      `;
    } else if (isM2) {
      dimensaoHtml = `
        <span>${this._fmtNum(w)}m &times; ${this._fmtNum(h)}m</span>
        <span class="cubagem-badge" title="Cubagem unitária em m²">
          Cubagem do Item: ${this._fmtNum(unitArea)} m² / un
        </span>
      `;
    } else if (isLinear) {
      dimensaoHtml = `
        <span>${this._fmtNum(w)}m linear</span>
        <span class="cubagem-badge">${this._fmtNum(unitArea)} m / un</span>
      `;
    } else {
      dimensaoHtml = `<span>Peça Unitária (${this._esc(it.tipo_calculo || 'unidade')})</span>`;
    }

    let areaTotalHtml = '-';
    if (is3D && it.specs3d) {
      const totalG = (Number(it.specs3d.gramas || 0) * qty);
      const totalHrs = (Number(it.specs3d.totalHours || 0) * qty);
      areaTotalHtml = `${this._fmtNum(totalG, 0)}g filamento &bull; ~${this._fmtNum(totalHrs, 1)}h máquina`;
    } else if (isM2) {
      areaTotalHtml = `${this._fmtNum(totalArea)} m²`;
    } else if (isLinear) {
      areaTotalHtml = `${this._fmtNum(totalArea)} m lineares`;
    }

    const specs3dExtraRow = (is3D && it.specs3d) ? `
      <div class="row">
        <span class="label">Especificação 3D:</span>
        <span class="val">
          <strong>${this._esc(it.specs3d.materialLabel || it.specs3d.material)}</strong> |
          Cores: <strong>${this._esc(it.specs3d.coresQtd)} ${it.specs3d.coresQtd == 1 ? 'Cor' : 'Cores'}${it.specs3d.coresNomes ? ' (' + this._esc(it.specs3d.coresNomes) + ')' : ''}</strong> |
          Camada: <strong>${this._esc(it.specs3d.qualidadeLabel || it.specs3d.qualidade)}</strong>
        </span>
      </div>
    ` : '';

    const calcLabelMap = {
      'm2': 'm² (Largura × Comprimento)',
      'linear': 'Metro Linear',
      'unidade': 'Unidade',
      'servico': 'Serviço',
      'hora': 'Hora',
      'diaria': 'Diária',
      'L': 'Litro (L)',
      '3d': 'Impressão 3D (Filamento + Tempo)'
    };

    return `
      <section class="os-a4-page ${pageIndex < totalPages - 1 ? 'page-break' : ''}">
        <!-- Cabeçalho Superior -->
        <div class="os-header">
          <div>${logoBlock}</div>
          <div style="text-align:right;">
            <div class="os-title">Ordem de Serviço &bull; Item #${this._esc(itemCode)}</div>
            <div style="font-size:11px;color:#64748b;font-weight:600;margin-top:2px;">
              Folha ${pageIndex + 1} de ${totalPages} &bull; Produção Interna (Sem Valores Financeiros)
            </div>
          </div>
        </div>

        <!-- Identificação do Item + Cliente reposicionado logo abaixo do código do item (Marcação Amarela Imagem 1) -->
        <div class="os-client-banner">
          <div style="font-size:13px;font-weight:800;color:#1e40af;letter-spacing:0.3px;">
            ITEM #${this._esc(itemCode)}
          </div>
          <div style="font-size:17px;font-weight:700;color:#0f172a;margin-top:3px;">
            <span style="color:#475569;font-weight:600;">Cliente:</span> ${this._esc(clientName)}
          </div>
        </div>

        <!-- Corpo Principal: Arte à Esquerda + Especificações Técnicas à Direita -->
        <div class="os-grid">
          <div class="col-img">
            ${it.arte_url
              ? `<img src="${this._esc(it.arte_url)}" alt="Arte Item #${this._esc(itemCode)}">`
              : `<div class="no-art-box">Sem Arte Anexada<br><span style="font-size:11px;">Item #${this._esc(itemCode)}</span></div>`
            }
            <div style="text-align:center;margin-top:8px;font-size:11px;font-weight:700;color:#475569;font-family:monospace;">
              CÓD. ITEM: #${this._esc(itemCode)}
            </div>
          </div>

          <div class="col-details">
            <div class="row">
              <span class="label">Produto:</span>
              <span class="val" style="font-weight:700;font-size:16px;">${this._esc(it.produto_nome || 'Produto / Serviço')}</span>
            </div>
            <div class="row">
              <span class="label">Detalhes:</span>
              <span class="val">${this._esc(it.descricao || '-')}</span>
            </div>
            <div class="row">
              <span class="label">Cálculo:</span>
              <span class="val">${this._esc(calcLabelMap[it.tipo_calculo] || it.tipo_calculo || '-')}</span>
            </div>
            <div class="row">
              <span class="label">Dimensões:</span>
              <span class="val" style="display:inline-flex;flex-wrap:wrap;align-items:center;gap:10px;">
                ${dimensaoHtml}
              </span>
            </div>
            ${specs3dExtraRow}
            <div class="row">
              <span class="label">Quantidade:</span>
              <span class="val" style="font-size:18px;font-weight:800;color:#0f172a;">${qty} un</span>
            </div>
            <div class="row">
              <span class="label">${is3D ? 'Consumo Total:' : 'Área Total:'}</span>
              <span class="val" style="font-weight:800;color:#1d4ed8;font-size:16px;">${areaTotalHtml}</span>
            </div>

            <!-- Bloco Azul Claro (Imagem 1): Data + Prazo de Entrega + Autorizado Por -->
            <div class="os-schedule-auth-box">
              <div class="sched-grid">
                <div>
                  <span class="sched-label">📅 Data de Emissão</span>
                  <div class="sched-val">${this._esc(dataEmissao)}</div>
                </div>
                <div>
                  <span class="sched-label">🚚 Prazo de Entrega</span>
                  <div class="sched-val" style="color:#b91c1c;">${this._esc(prazoEntrega)}</div>
                </div>
              </div>
              <div class="auth-strip">
                <div>
                  <span class="sched-label">✅ Autorizado por</span>
                  <div style="font-size:14px;font-weight:800;color:#0f172a;">${this._esc(autorizador)}</div>
                </div>
                <div style="text-align:right;">
                  <span class="sched-label">Data Autorização</span>
                  <div style="font-size:13px;font-weight:700;color:#334155;">${this._esc(dataAutorizacao)}</div>
                </div>
              </div>
            </div>

            ${ctx.observacoes ? `
              <div style="margin-top:12px;padding:10px 12px;background:#fffbeb;border:1px solid #fcd34d;border-radius:8px;font-size:12px;color:#78350f;">
                <strong>Obs. Técnicas:</strong> ${this._esc(ctx.observacoes)}
              </div>
            ` : ''}
          </div>
        </div>

        <!-- Rodapé de Conferência de Chão de Fábrica -->
        <div class="os-footer">
          <div class="check-row">
            <span>&#9744; Arte Conferida</span>
            <span>&#9744; ${is3D ? 'Fatiamento / Impressão 3D' : 'Impressão / Recorte'}</span>
            <span>&#9744; Acabamento</span>
            <span>&#9744; Controle de Qualidade</span>
            <span>&#9744; Expedição</span>
          </div>
          <div class="sign-row">
            <div>Produzido por: _____________________________________</div>
            <div>Conferido em: ____/____/______ &nbsp;&nbsp; Ass.: ______________________</div>
          </div>
        </div>
      </section>
    `;
  },

  wrapA4DocumentHtml(title, bodyContent) {
    return `<!DOCTYPE html>
      <html lang="pt-BR">
      <head>
        <meta charset="utf-8">
        <title>${this._esc(title)}</title>
        <style>
          @page { size: A4 portrait; margin: 12mm; }
          * { box-sizing: border-box; }
          body { font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 16px; color: #1e293b; background: #fff; }
          .os-a4-page { width: 100%; min-height: 265mm; display: flex; flex-direction: column; justify-content: space-between; padding: 6px; }
          .page-break { page-break-after: always; break-after: page; }
          .os-header { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #cbd5e1; padding-bottom: 12px; margin-bottom: 14px; }
          .os-title { font-size: 20px; font-weight: 800; color: #1e40af; }
          .os-client-banner { background: #f8fafc; border-left: 4px solid #2563eb; border-top: 1px solid #e2e8f0; border-right: 1px solid #e2e8f0; border-bottom: 1px solid #e2e8f0; border-radius: 8px; padding: 10px 14px; margin-bottom: 18px; }
          .os-grid { display: flex; gap: 24px; align-items: flex-start; flex: 1; }
          .col-img { flex: 0 0 260px; }
          .col-img img { width: 100%; max-height: 410px; object-fit: contain; border: 1px solid #cbd5e1; padding: 6px; border-radius: 10px; background: #fff; }
          .no-art-box { padding: 90px 16px; text-align: center; border: 2px dashed #cbd5e1; border-radius: 10px; color: #94a3b8; font-weight: 600; font-size: 13px; }
          .col-details { flex: 1; font-size: 14px; }
          .row { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; border-bottom: 1px solid #f1f5f9; padding-bottom: 8px; }
          .label { font-weight: 700; color: #475569; min-width: 125px; flex-shrink: 0; font-size: 13px; }
          .val { color: #0f172a; font-weight: 500; flex: 1; }
          .cubagem-badge { display: inline-block; padding: 3px 10px; border-radius: 6px; background: #fff7ed; color: #c2410c; border: 1.5px solid #fb923c; font-weight: 800; font-size: 13px; font-family: monospace; }
          .os-schedule-auth-box { margin-top: 18px; padding: 14px 16px; background: #f0f9ff; border: 2px solid #38bdf8; border-radius: 12px; }
          .sched-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; padding-bottom: 10px; border-bottom: 1px dashed #7dd3fc; }
          .sched-label { font-size: 10px; font-weight: 800; text-transform: uppercase; color: #0369a1; letter-spacing: 0.4px; display: block; margin-bottom: 2px; }
          .sched-val { font-size: 16px; font-weight: 800; color: #0f172a; }
          .auth-strip { display: flex; justify-content: space-between; align-items: flex-end; padding-top: 10px; }
          .os-footer { margin-top: 20px; border-top: 2px solid #e2e8f0; padding-top: 12px; }
          .check-row { display: flex; justify-content: space-between; flex-wrap: wrap; gap: 8px; font-size: 12px; font-weight: 700; color: #334155; margin-bottom: 14px; }
          .sign-row { display: flex; justify-content: space-between; gap: 12px; font-size: 11px; color: #475569; font-weight: 600; }
          .mgmt-table { width: 100%; border-collapse: collapse; font-size: 11px; margin-top: 10px; }
          .mgmt-table th { background: #0f172a; color: #fff; text-align: left; padding: 7px 8px; font-size: 10px; text-transform: uppercase; }
          .mgmt-table td { padding: 6px 8px; border-bottom: 1px solid #e2e8f0; vertical-align: top; }
          .mgmt-table tr:nth-child(even) { background: #f8fafc; }
          .kpi-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin: 14px 0; }
          .kpi-card { border: 1px solid #cbd5e1; border-radius: 10px; padding: 10px 12px; background: #f8fafc; }
          .kpi-card small { display: block; font-size: 10px; font-weight: 700; text-transform: uppercase; color: #64748b; }
          .kpi-card strong { font-size: 18px; color: #0f172a; font-family: monospace; }
          .badge-red { background: #fee2e2; color: #991b1b; padding: 2px 6px; border-radius: 4px; font-weight: 800; font-size: 10px; }
          .badge-amber { background: #fef3c7; color: #92400e; padding: 2px 6px; border-radius: 4px; font-weight: 800; font-size: 10px; }
          .badge-green { background: #dcfce7; color: #166534; padding: 2px 6px; border-radius: 4px; font-weight: 800; font-size: 10px; }
          .no-print-bar { display: flex; justify-content: flex-end; gap: 8px; margin-bottom: 12px; padding-bottom: 10px; border-bottom: 1px solid #e2e8f0; }
          .no-print-btn { padding: 8px 16px; border-radius: 8px; border: none; font-weight: 700; font-size: 12px; cursor: pointer; background: #2563eb; color: #fff; }
          @media print {
            body { padding: 0; }
            .no-print-bar { display: none !important; }
            .os-a4-page { min-height: auto; height: 268mm; }
          }
        </style>
      </head>
      <body>
        <div class="no-print-bar">
          <button class="no-print-btn" onclick="window.print()">🖨️ Imprimir / Salvar PDF A4</button>
        </div>
        ${bodyContent}
        <script>setTimeout(function(){ window.print(); }, 250);</script>
      </body>
      </html>`;
  },

  printSingleItemA4(item, ctx = {}) {
    if (!item) return;
    const html = this.wrapA4DocumentHtml(
      `O.S. Item #${item.item_id || '----'}`,
      this.buildSingleItemOsPageHtml(item, ctx, 0, 1)
    );
    if (window.salesModule && window.salesModule.openPrintDocument) {
      window.salesModule.openPrintDocument(html, `OS-Item-${item.item_id || ''}`);
    }
  },

  printOrderOsPerItemA4(orderId = null) {
    const orders = window.store?.getOrders ? window.store.getOrders() : [];
    const clients = window.store?.getClients ? window.store.getClients() : [];

    let order = null;
    if (orderId) {
      order = orders.find(o => String(o.id) === String(orderId) || String(o.numero) === String(orderId));
    } else if (window.salesModule?.currentEditingOrderId) {
      order = orders.find(o => String(o.id) === String(window.salesModule.currentEditingOrderId));
    }

    const activeItems = (order && order.itens && order.itens.length > 0)
      ? order.itens
      : (window.salesModule?.activeItems || []);

    const releasedItems = activeItems.filter(it => it.liberado_os !== false);
    if (!releasedItems.length) {
      alert('Nenhum item liberado para emitir O.S. (1 folha A4 por item).');
      return;
    }

    const clientId = order?.cliente_id || document.querySelector('select[name="cliente_id"]')?.value;
    const client = clients.find(c => String(c.id) === String(clientId));
    const clientSelect = document.querySelector('select[name="cliente_id"]');
    const clientName = client
      ? `${client.nome}${client.cpf_cnpj ? ' (' + client.cpf_cnpj + ')' : ''}`
      : (order?.cliente_nome || (clientSelect && clientSelect.selectedIndex > 0 ? clientSelect.options[clientSelect.selectedIndex].text : 'Consumidor Final'));

    const auth = this.getAuthorizationInfo(order);
    const obs = order?.observacoes || document.querySelector('textarea[name="observacoes"]')?.value || '';

    const pagesHtml = releasedItems.map((it, idx) =>
      this.buildSingleItemOsPageHtml(it, {
        clientName,
        dataEmissao: auth.dataEmissao,
        prazoEntrega: auth.prazoEntrega,
        autorizador: auth.autorizador,
        dataAutorizacao: auth.dataAutorizacao,
        observacoes: obs,
        fallbackCode: `${order?.numero || 'OS'}${String(idx + 1).padStart(2, '0')}`
      }, idx, releasedItems.length)
    ).join('');

    const html = this.wrapA4DocumentHtml(`O.S. por Item (${releasedItems.length} folhas A4)`, pagesHtml);
    if (window.salesModule && window.salesModule.openPrintDocument) {
      window.salesModule.openPrintDocument(html, `OS-Por-Item-${order?.numero || 'A4'}`);
    }
  },

  /* ---------------------------------------------------------------------------
     2. CENTRAL DE RELATÓRIOS GERENCIAIS (MODAL + 5 RELATÓRIOS IMPRIMÍVEIS A4)
     --------------------------------------------------------------------------- */
  openReportsHubModal() {
    const modalId = 'grafsis-reports-hub-modal';
    document.getElementById(modalId)?.remove();

    const orders = (window.store?.getOrders ? window.store.getOrders() : []).slice()
      .sort((a, b) => new Date(b.created_at || b.data_criacao || 0) - new Date(a.created_at || a.data_criacao || 0));
    const clients = window.store?.getClients ? window.store.getClients() : [];

    const today = new Date();
    const firstDayMonth = new Date(today.getFullYear(), today.getMonth(), 1).toISOString().split('T')[0];
    const todayStr = today.toISOString().split('T')[0];

    const orderOptions = orders.slice(0, 60).map(o => {
      const cl = clients.find(c => String(c.id) === String(o.cliente_id));
      const cName = cl ? cl.nome : (o.cliente_nome || 'Cliente');
      const count = (o.itens || []).length;
      return `<option value="${o.id}">#${o.numero || String(o.id).slice(0, 6)} — ${this._esc(cName)} (${count} ${count === 1 ? 'item' : 'itens'})</option>`;
    }).join('');

    const modalHtml = `
      <div id="${modalId}" class="fixed inset-0 z-[70] bg-slate-950/75 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto">
        <div class="bg-white dark:bg-slate-900 rounded-3xl max-w-4xl w-full p-6 shadow-2xl border border-slate-200 dark:border-slate-700 space-y-5 max-h-[92vh] overflow-y-auto">
          <div class="flex justify-between items-center pb-4 border-b border-slate-100 dark:border-slate-800">
            <div class="flex items-center gap-3">
              <div class="w-11 h-11 rounded-2xl bg-gradient-to-br from-blue-600 to-indigo-700 text-white flex items-center justify-center text-xl shadow-md">📊</div>
              <div>
                <h2 class="text-lg sm:text-xl font-black text-slate-900 dark:text-white">Central de Relatórios Gerenciais & O.S. A4</h2>
                <p class="text-xs text-slate-500">Relatórios prontos para impressão em A4 — produção, cubagem m², impressão 3D, operadores e expedição</p>
              </div>
            </div>
            <button type="button" onclick="document.getElementById('${modalId}').remove()" class="w-9 h-9 rounded-xl bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 text-slate-500 font-bold text-xl flex items-center justify-center cursor-pointer">&times;</button>
          </div>

          <!-- Filtros de Período -->
          <div class="p-3.5 bg-slate-50 dark:bg-slate-800/80 rounded-2xl border border-slate-200 dark:border-slate-700 grid grid-cols-1 sm:grid-cols-3 gap-3 items-end">
            <div>
              <label class="block text-[10px] font-bold uppercase text-slate-500 mb-1">Período — Data Início</label>
              <input type="date" id="rep-date-start" value="${firstDayMonth}" class="w-full px-3 py-2 border border-slate-300 rounded-xl text-xs font-bold bg-white">
            </div>
            <div>
              <label class="block text-[10px] font-bold uppercase text-slate-500 mb-1">Período — Data Fim</label>
              <input type="date" id="rep-date-end" value="${todayStr}" class="w-full px-3 py-2 border border-slate-300 rounded-xl text-xs font-bold bg-white">
            </div>
            <div class="text-[11px] text-slate-500 font-medium bg-white dark:bg-slate-900 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700">
              Total na base: <strong class="text-slate-800 dark:text-white">${orders.length}</strong> operações registradas
            </div>
          </div>

          <!-- Grid de Relatórios -->
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <!-- 1. O.S. 1 Folha A4 por Item -->
            <div class="md:col-span-2 p-4 rounded-2xl border-2 border-blue-300 bg-blue-50/50 dark:bg-blue-950/20 space-y-3">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <div>
                  <span class="text-[10px] font-black uppercase px-2 py-0.5 rounded bg-blue-600 text-white">Novo Padrão Chão de Fábrica</span>
                  <h3 class="text-sm font-black text-slate-900 dark:text-white mt-1">1. Ordem de Serviço — 1 Folha A4 para Cada Item</h3>
                  <p class="text-xs text-slate-600 dark:text-slate-400">Sem valores financeiros, cliente abaixo do código do item, cubagem m² unitária/total, data, prazo de entrega e quem autorizou.</p>
                </div>
              </div>
              <div class="flex flex-col sm:flex-row gap-2">
                <select id="rep-os-order-select" class="flex-1 px-3 py-2 border border-blue-300 rounded-xl text-xs font-bold bg-white text-slate-800">
                  ${orderOptions || '<option value="">Nenhum pedido encontrado</option>'}
                </select>
                <button type="button" onclick="grafsisReports.printOrderOsPerItemA4(document.getElementById('rep-os-order-select')?.value)" class="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-black shadow cursor-pointer whitespace-nowrap">
                  🖨️ Imprimir 1 A4 / Item
                </button>
                <button type="button" onclick="grafsisReports.printAllActiveProductionOsPerItem()" class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-black shadow cursor-pointer whitespace-nowrap" title="Imprime 1 folha A4 para cada item de TODOS os pedidos atualmente em produção">
                  📚 Lote Produção Ativa
                </button>
              </div>
            </div>

            <!-- 2. Mapa de Produção por Prazo -->
            <div class="p-4 rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800/60 flex flex-col justify-between gap-3">
              <div>
                <h3 class="text-sm font-black text-slate-900 dark:text-white flex items-center gap-1.5">🗓️ 2. Mapa de Produção & Fila por Prazo</h3>
                <p class="text-xs text-slate-500 mt-1">Lista itens ativos ordenados por urgência (Atrasados → Hoje → Próximos dias) com cubagem m²/3D e fase atual, sem valores financeiros.</p>
              </div>
              <button type="button" onclick="grafsisReports.printProductionScheduleReport()" class="w-full py-2.5 bg-amber-500 hover:bg-amber-600 text-white rounded-xl text-xs font-black shadow-sm cursor-pointer">
                🖨️ Gerar Mapa de Produção A4
              </button>
            </div>

            <!-- 3. Consumo de Materiais m² e Impressão 3D -->
            <div class="p-4 rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800/60 flex flex-col justify-between gap-3">
              <div>
                <h3 class="text-sm font-black text-slate-900 dark:text-white flex items-center gap-1.5">📐 3. Consumo de Materiais (m²) & Filamento 3D</h3>
                <p class="text-xs text-slate-500 mt-1">Totaliza m² produzidos por material (Lonas, Vinis, ACM) e consumo de filamento 3D em gramas/kg + horas de impressora (PLA, PETG, ABS, TPU).</p>
              </div>
              <button type="button" onclick="grafsisReports.printMaterialsAnd3DReport()" class="w-full py-2.5 bg-violet-600 hover:bg-violet-700 text-white rounded-xl text-xs font-black shadow-sm cursor-pointer">
                🖨️ Gerar Relatório Materiais & 3D
              </button>
            </div>

            <!-- 4. Desempenho por Operador & Autorizações -->
            <div class="p-4 rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800/60 flex flex-col justify-between gap-3">
              <div>
                <h3 class="text-sm font-black text-slate-900 dark:text-white flex items-center gap-1.5">👥 4. Desempenho por Operador & Conversão</h3>
                <p class="text-xs text-slate-500 mt-1">Ranking de vendas, autorizações de O.S., faturamento por operador, ticket médio e taxa de conversão (Orçamento → Venda).</p>
              </div>
              <button type="button" onclick="grafsisReports.printOperatorPerformanceReport()" class="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-black shadow-sm cursor-pointer">
                🖨️ Gerar Relatório Gerencial de Equipe
              </button>
            </div>

            <!-- 5. Romaneio de Expedição e Entrega -->
            <div class="p-4 rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800/60 flex flex-col justify-between gap-3">
              <div>
                <h3 class="text-sm font-black text-slate-900 dark:text-white flex items-center gap-1.5">🚚 5. Romaneio de Expedição & Entregas</h3>
                <p class="text-xs text-slate-500 mt-1">Checklist pronto para entregador/balcão com código dos itens, cliente, WhatsApp, endereço e campo de assinatura de recebimento.</p>
              </div>
              <button type="button" onclick="grafsisReports.printDispatchManifestReport()" class="w-full py-2.5 bg-slate-800 hover:bg-slate-900 text-white rounded-xl text-xs font-black shadow-sm cursor-pointer">
                🖨️ Gerar Romaneio de Expedição A4
              </button>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', modalHtml);
  },

  _getPeriodOrders() {
    const startStr = document.getElementById('rep-date-start')?.value || '';
    const endStr = document.getElementById('rep-date-end')?.value || '';
    const orders = window.store?.getOrders ? window.store.getOrders() : [];
    return orders.filter(o => {
      const raw = (o.created_at || o.data_criacao || '').slice(0, 10);
      if (startStr && raw && raw < startStr) return false;
      if (endStr && raw && raw > endStr) return false;
      return true;
    });
  },

  printAllActiveProductionOsPerItem() {
    const orders = window.store?.getOrders ? window.store.getOrders() : [];
    const clients = window.store?.getClients ? window.store.getClients() : [];
    const activePhases = ['liberado', 'producao', 'acabamento'];
    const activeOrders = orders.filter(o => activePhases.includes((o.status_fase || '').toLowerCase()));

    const allPages = [];
    activeOrders.forEach(order => {
      const cl = clients.find(c => String(c.id) === String(order.cliente_id));
      const clientName = cl ? `${cl.nome}${cl.cpf_cnpj ? ' (' + cl.cpf_cnpj + ')' : ''}` : (order.cliente_nome || 'Consumidor Final');
      const auth = this.getAuthorizationInfo(order);
      (order.itens || []).filter(it => it.liberado_os !== false).forEach((it, idx) => {
        allPages.push({
          it,
          ctx: {
            clientName,
            dataEmissao: auth.dataEmissao,
            prazoEntrega: auth.prazoEntrega,
            autorizador: auth.autorizador,
            dataAutorizacao: auth.dataAutorizacao,
            observacoes: order.observacoes || '',
            fallbackCode: `${order.numero || 'OS'}${String(idx + 1).padStart(2, '0')}`
          }
        });
      });
    });

    if (!allPages.length) {
      alert('Não há itens em fases ativas de produção (Liberação, Produção ou Acabamento) para imprimir em lote.');
      return;
    }
    const html = this.wrapA4DocumentHtml(
      `Lote O.S. Produção (${allPages.length} folhas A4)`,
      allPages.map((p, i) => this.buildSingleItemOsPageHtml(p.it, p.ctx, i, allPages.length)).join('')
    );
    window.salesModule?.openPrintDocument(html, 'Lote-OS-Producao-A4');
  },

  printProductionScheduleReport() {
    const company = this.getCompanyHeader();
    const orders = window.store?.getOrders ? window.store.getOrders() : [];
    const clients = window.store?.getClients ? window.store.getClients() : [];
    const todayStr = new Date().toISOString().split('T')[0];

    const activeOrders = orders
      .filter(o => !['entregue', 'cancelado', 'orcamento'].includes((o.status_fase || '').toLowerCase()))
      .sort((a, b) => (a.previsao_entrega || '9999-12-31').localeCompare(b.previsao_entrega || '9999-12-31'));

    let totalM2 = 0;
    let total3DG = 0;
    let atrasados = 0;
    let hoje = 0;
    const rows = [];

    activeOrders.forEach(o => {
      const cl = clients.find(c => String(c.id) === String(o.cliente_id));
      const cName = cl ? cl.nome : (o.cliente_nome || 'Cliente');
      const auth = this.getAuthorizationInfo(o);
      const prazo = o.previsao_entrega || '';
      let urgBadge = '<span class="badge-green">NO PRAZO</span>';
      if (prazo && prazo < todayStr) { urgBadge = '<span class="badge-red">ATRASADO</span>'; atrasados++; }
      else if (prazo && prazo === todayStr) { urgBadge = '<span class="badge-amber">HOJE</span>'; hoje++; }

      (o.itens || []).forEach((it, idx) => {
        const qty = Number(it.quantidade || 1);
        const m2 = it.tipo_calculo === 'm2' ? (Number(it.area_m2) || (Number(it.largura_x || 0) * Number(it.comprimento_y || 0))) * qty : 0;
        const g3d = it.specs3d ? Number(it.specs3d.gramas || 0) * qty : 0;
        totalM2 += m2;
        total3DG += g3d;
        const medida = it.specs3d
          ? `3D ${it.specs3d.material} (${g3d}g / ${it.specs3d.timeStr})`
          : (it.tipo_calculo === 'm2' ? `${this._fmtNum(it.largura_x)}x${this._fmtNum(it.comprimento_y)}m (${this._fmtNum(m2)} m²)` : `${qty} un`);

        rows.push(`
          <tr>
            <td style="font-family:monospace;font-weight:800;color:#1e40af;">#${this._esc(it.item_id || ((o.numero || '') + String(idx + 1).padStart(2, '0')))}</td>
            <td><strong>${this._esc(cName)}</strong></td>
            <td><strong>${this._esc(it.produto_nome || '')}</strong><div style="font-size:10px;color:#64748b;">${this._esc(it.descricao || '')}</div></td>
            <td style="font-family:monospace;">${medida}</td>
            <td style="text-align:center;font-weight:800;">${qty}</td>
            <td style="text-transform:uppercase;font-weight:700;">${this._esc(o.status_fase || 'producao')}</td>
            <td>${this._esc(auth.prazoEntrega)}<div style="margin-top:2px;">${urgBadge}</div></td>
            <td>${this._esc(auth.autorizador)}</td>
          </tr>
        `);
      });
    });

    const body = `
      <div class="os-header">
        <div><strong style="font-size:18px;">${this._esc(company.name)}</strong><div style="font-size:11px;color:#64748b;">Emitido em ${new Date().toLocaleString('pt-BR')}</div></div>
        <div style="text-align:right;"><div class="os-title">Mapa de Produção & Fila por Prazo</div><div style="font-size:11px;color:#64748b;">Relatório Operacional (Sem Valores Financeiros)</div></div>
      </div>
      <div class="kpi-row">
        <div class="kpi-card"><small>Itens na Fila</small><strong>${rows.length}</strong></div>
        <div class="kpi-card"><small>Atrasados / Hoje</small><strong style="color:#b91c1c;">${atrasados} / ${hoje}</strong></div>
        <div class="kpi-card"><small>Cubagem Total m²</small><strong style="color:#1d4ed8;">${this._fmtNum(totalM2)} m²</strong></div>
        <div class="kpi-card"><small>Filamento 3D na Fila</small><strong style="color:#6d28d9;">${this._fmtNum(total3DG, 0)} g</strong></div>
      </div>
      <table class="mgmt-table">
        <thead><tr><th>Item</th><th>Cliente</th><th>Produto / Detalhes</th><th>Cubagem / 3D</th><th>Qtd</th><th>Fase</th><th>Prazo</th><th>Autorizado Por</th></tr></thead>
        <tbody>${rows.length ? rows.join('') : '<tr><td colspan="8" style="text-align:center;padding:20px;color:#94a3b8;">Nenhum item ativo na fila de produção.</td></tr>'}</tbody>
      </table>
    `;
    window.salesModule?.openPrintDocument(this.wrapA4DocumentHtml('Mapa de Produção - GRAFSIS', body), 'Mapa-Producao-A4');
  },

  printMaterialsAnd3DReport() {
    const company = this.getCompanyHeader();
    const orders = this._getPeriodOrders().filter(o => (o.status_fase || '').toLowerCase() !== 'cancelado');
    const byMaterial = {};
    const by3D = {};
    let totalM2 = 0, totalLinear = 0, total3DG = 0, total3DHours = 0, total3DRevenue = 0;

    orders.forEach(o => {
      (o.itens || []).forEach(it => {
        const qty = Number(it.quantidade || 1);
        const val = Number(it.valor_total || 0);
        if (it.specs3d || it.tipo_calculo === '3d') {
          const mat = (it.specs3d && it.specs3d.material) || 'PLA';
          const g = Number(it.specs3d?.gramas || 0) * qty;
          const hrs = Number(it.specs3d?.totalHours || 0) * qty;
          if (!by3D[mat]) by3D[mat] = { count: 0, gramas: 0, horas: 0, revenue: 0 };
          by3D[mat].count += qty;
          by3D[mat].gramas += g;
          by3D[mat].horas += hrs;
          by3D[mat].revenue += val;
          total3DG += g;
          total3DHours += hrs;
          total3DRevenue += val;
        } else {
          const key = it.produto_nome || 'Outros';
          if (!byMaterial[key]) byMaterial[key] = { tipo: it.tipo_calculo || 'unidade', qtd: 0, m2: 0, linear: 0, revenue: 0 };
          byMaterial[key].qtd += qty;
          byMaterial[key].revenue += val;
          if (it.tipo_calculo === 'm2') {
            const area = (Number(it.area_m2) || (Number(it.largura_x || 0) * Number(it.comprimento_y || 0))) * qty;
            byMaterial[key].m2 += area;
            totalM2 += area;
          } else if (it.tipo_calculo === 'linear') {
            const lin = Number(it.largura_x || 0) * qty;
            byMaterial[key].linear += lin;
            totalLinear += lin;
          }
        }
      });
    });

    const matRows = Object.entries(byMaterial).sort((a, b) => b[1].m2 - a[1].m2 || b[1].revenue - a[1].revenue).map(([name, d]) => `
      <tr>
        <td><strong>${this._esc(name)}</strong></td>
        <td style="text-transform:uppercase;">${this._esc(d.tipo)}</td>
        <td style="text-align:center;">${d.qtd}</td>
        <td style="font-family:monospace;font-weight:700;color:#1d4ed8;">${d.m2 > 0 ? this._fmtNum(d.m2) + ' m²' : (d.linear > 0 ? this._fmtNum(d.linear) + ' m lin' : '-')}</td>
        <td style="text-align:right;font-family:monospace;font-weight:700;">R$ ${this._fmtMoney(d.revenue)}</td>
      </tr>
    `).join('');

    const rows3d = Object.entries(by3D).map(([mat, d]) => `
      <tr>
        <td><strong>${this._esc(mat === 'TPU' ? 'TPU / PTU' : mat)}</strong></td>
        <td style="text-align:center;">${d.count} peças</td>
        <td style="font-family:monospace;font-weight:700;color:#6d28d9;">${this._fmtNum(d.gramas, 0)} g (${this._fmtNum(d.gramas / 1000, 2)} kg)</td>
        <td style="font-family:monospace;">${this._fmtNum(d.horas, 1)} h</td>
        <td style="text-align:right;font-family:monospace;font-weight:700;">R$ ${this._fmtMoney(d.revenue)}</td>
      </tr>
    `).join('');

    const pStart = this._fmtDate(document.getElementById('rep-date-start')?.value);
    const pEnd = this._fmtDate(document.getElementById('rep-date-end')?.value);

    const body = `
      <div class="os-header">
        <div><strong style="font-size:18px;">${this._esc(company.name)}</strong><div style="font-size:11px;color:#64748b;">Período: ${pStart} até ${pEnd}</div></div>
        <div style="text-align:right;"><div class="os-title">Consumo de Materiais (m²) & Impressão 3D</div><div style="font-size:11px;color:#64748b;">Relatório Gerencial de Produção</div></div>
      </div>
      <div class="kpi-row">
        <div class="kpi-card"><small>Total Cubagem m²</small><strong style="color:#1d4ed8;">${this._fmtNum(totalM2)} m²</strong></div>
        <div class="kpi-card"><small>Metros Lineares</small><strong>${this._fmtNum(totalLinear)} m</strong></div>
        <div class="kpi-card"><small>Filamento 3D Total</small><strong style="color:#6d28d9;">${this._fmtNum(total3DG / 1000, 2)} kg</strong></div>
        <div class="kpi-card"><small>Horas Máquina 3D</small><strong>${this._fmtNum(total3DHours, 1)} h</strong></div>
      </div>
      <h3 style="margin:14px 0 4px 0;font-size:13px;text-transform:uppercase;color:#1e293b;">1. Comunicação Visual & Gráfica (m² / Linear / Unitário)</h3>
      <table class="mgmt-table">
        <thead><tr><th>Material / Produto</th><th>Tipo</th><th style="text-align:center;">Qtd Peças</th><th>Volume / Cubagem</th><th style="text-align:right;">Receita Total</th></tr></thead>
        <tbody>${matRows || '<tr><td colspan="5" style="text-align:center;color:#94a3b8;padding:12px;">Sem movimentações no período.</td></tr>'}</tbody>
      </table>
      <h3 style="margin:20px 0 4px 0;font-size:13px;text-transform:uppercase;color:#5b21b6;">2. Impressão 3D por Filamento (PLA, PETG, ABS, TPU/PTU)</h3>
      <table class="mgmt-table">
        <thead><tr><th>Filamento</th><th style="text-align:center;">Peças</th><th>Consumo (g / kg)</th><th>Horas Máquina</th><th style="text-align:right;">Faturamento 3D</th></tr></thead>
        <tbody>${rows3d || '<tr><td colspan="5" style="text-align:center;color:#94a3b8;padding:12px;">Nenhuma impressão 3D registrada no período.</td></tr>'}</tbody>
      </table>
    `;
    window.salesModule?.openPrintDocument(this.wrapA4DocumentHtml('Consumo Materiais e 3D - GRAFSIS', body), 'Relatorio-Materiais-3D');
  },

  printOperatorPerformanceReport() {
    const company = this.getCompanyHeader();
    const orders = this._getPeriodOrders();
    const byOp = {};
    let totalOrc = 0, totalVendas = 0, totalFat = 0;

    orders.forEach(o => {
      const op = o.autorizo_producao || o.vendedor_nome || o.vendedor || o.operador_nome || 'Não atribuído';
      const tipo = (o.tipo_operacao || o.tipo || 'venda').toLowerCase();
      const val = Number(o.valor_final || o.valor_total || 0);
      const isSale = ['venda', 'patrocinio', 'permuta'].includes(tipo);

      if (!byOp[op]) byOp[op] = { orcamentos: 0, vendas: 0, itens: 0, faturamento: 0 };
      if (isSale) {
        byOp[op].vendas++;
        byOp[op].faturamento += val;
        totalVendas++;
        totalFat += val;
      } else {
        byOp[op].orcamentos++;
        totalOrc++;
      }
      byOp[op].itens += (o.itens || []).length;
    });

    const convGlobal = (totalVendas + totalOrc) > 0 ? ((totalVendas / (totalVendas + totalOrc)) * 100) : 0;
    const ticketGlobal = totalVendas > 0 ? (totalFat / totalVendas) : 0;

    const rows = Object.entries(byOp).sort((a, b) => b[1].faturamento - a[1].faturamento).map(([op, d]) => {
      const totalOps = d.vendas + d.orcamentos;
      const conv = totalOps > 0 ? ((d.vendas / totalOps) * 100) : 0;
      const ticket = d.vendas > 0 ? (d.faturamento / d.vendas) : 0;
      return `
        <tr>
          <td><strong>${this._esc(op)}</strong></td>
          <td style="text-align:center;">${d.vendas}</td>
          <td style="text-align:center;">${d.orcamentos}</td>
          <td style="text-align:center;font-weight:700;">${this._fmtNum(conv, 1)}%</td>
          <td style="text-align:center;">${d.itens}</td>
          <td style="text-align:right;font-family:monospace;">R$ ${this._fmtMoney(ticket)}</td>
          <td style="text-align:right;font-family:monospace;font-weight:800;color:#15803d;">R$ ${this._fmtMoney(d.faturamento)}</td>
        </tr>
      `;
    }).join('');

    const pStart = this._fmtDate(document.getElementById('rep-date-start')?.value);
    const pEnd = this._fmtDate(document.getElementById('rep-date-end')?.value);

    const body = `
      <div class="os-header">
        <div><strong style="font-size:18px;">${this._esc(company.name)}</strong><div style="font-size:11px;color:#64748b;">Período: ${pStart} até ${pEnd}</div></div>
        <div style="text-align:right;"><div class="os-title">Desempenho por Operador & Autorizações</div><div style="font-size:11px;color:#64748b;">Indicadores Comerciais & Produtividade</div></div>
      </div>
      <div class="kpi-row">
        <div class="kpi-card"><small>Vendas Fechadas</small><strong style="color:#15803d;">${totalVendas}</strong></div>
        <div class="kpi-card"><small>Conversão Global</small><strong style="color:#1d4ed8;">${this._fmtNum(convGlobal, 1)}%</strong></div>
        <div class="kpi-card"><small>Ticket Médio</small><strong>R$ ${this._fmtMoney(ticketGlobal)}</strong></div>
        <div class="kpi-card"><small>Faturamento Período</small><strong style="color:#15803d;">R$ ${this._fmtMoney(totalFat)}</strong></div>
      </div>
      <table class="mgmt-table">
        <thead><tr><th>Operador / Autorizador</th><th style="text-align:center;">Vendas</th><th style="text-align:center;">Orçamentos</th><th style="text-align:center;">Conversão</th><th style="text-align:center;">Itens</th><th style="text-align:right;">Ticket Médio</th><th style="text-align:right;">Faturamento</th></tr></thead>
        <tbody>${rows || '<tr><td colspan="7" style="text-align:center;color:#94a3b8;padding:16px;">Nenhuma operação no período selecionado.</td></tr>'}</tbody>
      </table>
    `;
    window.salesModule?.openPrintDocument(this.wrapA4DocumentHtml('Desempenho Operadores - GRAFSIS', body), 'Relatorio-Operadores-A4');
  },

  printDispatchManifestReport() {
    const company = this.getCompanyHeader();
    const orders = window.store?.getOrders ? window.store.getOrders() : [];
    const clients = window.store?.getClients ? window.store.getClients() : [];

    const readyOrders = orders.filter(o => ['acabamento', 'embalagem', 'producao', 'liberado'].includes((o.status_fase || '').toLowerCase()))
      .sort((a, b) => (a.previsao_entrega || '9999-12-31').localeCompare(b.previsao_entrega || '9999-12-31'));

    const rows = readyOrders.map(o => {
      const cl = clients.find(c => String(c.id) === String(o.cliente_id)) || {};
      const cName = cl.nome || o.cliente_nome || 'Cliente';
      const phone = cl.telefone_whatsapp || cl.telefone || '-';
      const addr = window.formatCleanAddress ? window.formatCleanAddress(cl) : (cl.endereco || '-');
      const itemsStr = (o.itens || []).map(it => `#${it.item_id || ''} ${it.produto_nome || ''} (${it.quantidade || 1}x)`).join('<br>');
      return `
        <tr>
          <td style="font-family:monospace;font-weight:800;">#${this._esc(o.numero || '')}</td>
          <td><strong>${this._esc(cName)}</strong><div style="font-size:10px;color:#475569;">${this._esc(phone)}</div><div style="font-size:10px;color:#64748b;">${this._esc(addr)}</div></td>
          <td style="font-size:10px;">${itemsStr || '-'}</td>
          <td>${this._fmtDate(o.previsao_entrega)}</td>
          <td style="min-width:130px;border-left:1px dashed #cbd5e1;color:#94a3b8;font-size:10px;">Nome / Assinatura:<br><br>______________________</td>
        </tr>
      `;
    }).join('');

    const body = `
      <div class="os-header">
        <div><strong style="font-size:18px;">${this._esc(company.name)}</strong><div style="font-size:11px;color:#64748b;">Data: ${new Date().toLocaleDateString('pt-BR')}</div></div>
        <div style="text-align:right;"><div class="os-title">Romaneio de Expedição & Entregas</div><div style="font-size:11px;color:#64748b;">Conferência de Saída e Assinatura do Destinatário</div></div>
      </div>
      <table class="mgmt-table">
        <thead><tr><th>Pedido</th><th>Cliente / Contato / Endereço</th><th>Itens & Códigos</th><th>Prazo</th><th>Recebimento</th></tr></thead>
        <tbody>${rows || '<tr><td colspan="5" style="text-align:center;color:#94a3b8;padding:18px;">Nenhum pedido aguardando expedição/entrega.</td></tr>'}</tbody>
      </table>
    `;
    window.salesModule?.openPrintDocument(this.wrapA4DocumentHtml('Romaneio de Expedição - GRAFSIS', body), 'Romaneio-Expedicao-A4');
  }
};
