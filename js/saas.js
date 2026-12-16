/* ==============================================================================
   GRAFSIS v1.011 - Ambiente Multi-Empresas SaaS por CNPJ (Chave Primária)
   - Cadastro de Clientes do Sistema SOMENTE por CNPJ (chave primária única)
   - Planos: Mensal R$ 99 (até 3 usuários), Semestral R$ 499 (até 6), Anual R$ 899 (ilimitado)
   - N Usuários cadastrados por CPF vinculados ao CNPJ + controle de limite do plano
   - Liberação / Bloqueio de acesso por CNPJ na mesma base de dados
   - Perfis: PROPRIETARIO (Master), GERENTE, VENDAS, FINANCEIRO, PRODUCAO
   ============================================================================== */

window.saasModule = {
  PLANS: {
    mensal:    { id: 'mensal',    label: 'Mensal',    price: 99.00,  maxUsers: 3,    days: 30,  desc: 'R$ 99,00 / mês • até 3 usuários' },
    semestral: { id: 'semestral', label: 'Semestral', price: 499.00, maxUsers: 6,    days: 180, desc: 'R$ 499,00 / 6 meses • até 6 usuários' },
    anual:     { id: 'anual',     label: 'Anual',     price: 899.00, maxUsers: 9999, days: 365, desc: 'R$ 899,00 / ano • usuários ilimitados' }
  },

  selectedCnpjKey: null,

  cleanDigits(v) {
    return String(v || '').replace(/\D/g, '');
  },

  formatCnpj(v) {
    const d = this.cleanDigits(v).slice(0, 14);
    if (d.length !== 14) return v || '';
    return d.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5');
  },

  formatCpf(v) {
    const d = this.cleanDigits(v).slice(0, 11);
    if (d.length !== 11) return v || '';
    return d.replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, '$1.$2.$3-$4');
  },

  isValidCnpj(cnpj) {
    const d = this.cleanDigits(cnpj);
    if (d.length !== 14 || /^(\d)\1+$/.test(d)) return false;
    const calc = (base, weights) => {
      let sum = 0;
      for (let i = 0; i < weights.length; i++) sum += parseInt(base[i], 10) * weights[i];
      const rem = sum % 11;
      return rem < 2 ? 0 : 11 - rem;
    };
    const d1 = calc(d, [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]);
    const d2 = calc(d, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]);
    return d1 === parseInt(d[12], 10) && d2 === parseInt(d[13], 10);
  },

  getCompanies() {
    const tenants = (window.store && typeof window.store.getTenants === 'function')
      ? window.store.getTenants()
      : [];
    return tenants;
  },

  getUsersForCompany(company) {
    const allUsers = (window.authModule && typeof window.authModule.getUsers === 'function')
      ? window.authModule.getUsers()
      : [];
    const cnpjClean = this.cleanDigits(company.cnpj);
    return allUsers.filter(u =>
      String(u.empresa_id) === String(company.id) ||
      (cnpjClean && this.cleanDigits(u.empresa_cnpj || u.empresa_id) === cnpjClean)
    );
  },

  getPlanInfo(company) {
    const raw = String(company.plano_id || company.pacote_mensal || 'mensal').toLowerCase();
    if (raw.includes('anual') || raw.includes('enterprise') || raw.includes('ilimit')) return this.PLANS.anual;
    if (raw.includes('semest')) return this.PLANS.semestral;
    return this.PLANS.mensal;
  },

  render() {
    const container = document.getElementById('view-container');
    if (!container) return;

    const currentUser = window.authModule?.getCurrentUser() || {};
    const role = String(currentUser.role || '').toUpperCase();
    const isSystemAdmin = role === 'ADMIN';
    const isMaster = role === 'PROPRIETARIO' || isSystemAdmin;

    let companies = this.getCompanies();
    if (!isSystemAdmin) {
      companies = companies.filter(c => String(c.id) === String(currentUser.empresa_id));
    }

    if (!this.selectedCnpjKey && companies.length > 0) {
      this.selectedCnpjKey = companies[0].id;
    }
    const selectedCompany = companies.find(c => c.id === this.selectedCnpjKey) || companies[0] || null;
    const selectedUsers = selectedCompany ? this.getUsersForCompany(selectedCompany) : [];
    const selectedPlan = selectedCompany ? this.getPlanInfo(selectedCompany) : this.PLANS.mensal;
    const usedSlots = selectedUsers.filter(u => u.role !== 'ADMIN').length;
    const maxSlots = selectedPlan.maxUsers;
    const limitReached = usedSlots >= maxSlots;

    const materialRequests = this.getMaterialRequests();

    container.innerHTML = `
      <div class="space-y-6">
        <!-- Cabeçalho do Ambiente Multi-CNPJ (ADMIN) ou Minha Empresa (PROPRIETARIO) -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <img src="assets/grafsis-logo.png" alt="GRAFSIS" class="w-12 h-12 rounded-2xl border border-slate-200 bg-white p-1 shadow-xs object-contain">
            <div>
              <h1 class="text-xl sm:text-2xl font-black text-slate-800 dark:text-white">${isSystemAdmin ? 'Empresas Clientes (CNPJ) &amp; Planos' : 'Minha Empresa (CNPJ) &amp; Usuários'}</h1>
              <p class="text-xs sm:text-sm text-slate-500">${isSystemAdmin ? 'Chave primária por CNPJ &bull; N usuários por CPF &bull; Liberação de acesso na mesma base de dados' : 'Dados exclusivos da sua empresa e gerenciamento dos usuários vinculados ao seu CNPJ'}</p>
            </div>
          </div>
          ${isSystemAdmin ? `
            <button type="button" onclick="saasModule.openNewCompanyModal()" class="px-4 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-black shadow-md shadow-blue-500/25 transition cursor-pointer">
              + Nova Empresa (CNPJ)
            </button>
          ` : ''}
        </div>

        ${isSystemAdmin ? `
        <!-- Cards de Planos Comerciais Oficiais (exclusivo ADMIN) -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
          ${Object.values(this.PLANS).map(pl => `
            <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 p-4 shadow-xs flex items-center justify-between">
              <div>
                <span class="text-[10px] font-black uppercase px-2 py-0.5 rounded-full bg-blue-50 text-blue-700 border border-blue-200">Plano ${pl.label}</span>
                <div class="text-xl font-black text-slate-900 dark:text-white mt-1.5 font-mono">R$ ${pl.price.toLocaleString('pt-BR', { minimumFractionDigits: 2 })}</div>
                <div class="text-xs text-slate-500 mt-0.5">${pl.maxUsers >= 9999 ? 'Usuários ILIMITADOS' : `Até ${pl.maxUsers} usuários por CNPJ`}</div>
              </div>
              <div class="text-2xl">${pl.id === 'anual' ? '👑' : pl.id === 'semestral' ? '🚀' : '⚡'}</div>
            </div>
          `).join('')}
        </div>
        ` : ''}

        <!-- Grade Principal: Lista de CNPJs à esquerda + Usuários do CNPJ selecionado à direita -->
        <div class="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <!-- Coluna Esquerda: Empresas Cadastradas por CNPJ -->
          <div class="lg:col-span-5 bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs overflow-hidden">
            <div class="px-4 py-3 bg-slate-50 dark:bg-slate-900/60 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <h2 class="text-xs font-black uppercase text-slate-700 dark:text-slate-200">${isSystemAdmin ? `Empresas Cadastradas (${companies.length})` : 'Dados da Minha Empresa'}</h2>
              <span class="text-[10px] font-bold text-slate-400">PK = CNPJ</span>
            </div>
            <div class="divide-y divide-slate-100 dark:divide-slate-800 max-h-[520px] overflow-y-auto">
              ${companies.length === 0 ? `<div class="p-6 text-center text-xs text-slate-400">Nenhuma empresa cadastrada.</div>` : companies.map(c => {
                const pl = this.getPlanInfo(c);
                const isSel = selectedCompany && selectedCompany.id === c.id;
                const ativo = c.ativo !== false;
                const uCount = this.getUsersForCompany(c).filter(u => u.role !== 'ADMIN').length;
                return `
                  <div onclick="saasModule.selectCompany('${c.id}')" class="p-4 cursor-pointer transition ${isSel ? 'bg-blue-50/80 dark:bg-blue-950/30 border-l-4 border-l-blue-600' : 'hover:bg-slate-50 dark:hover:bg-slate-800/40'}">
                    <div class="flex items-start justify-between gap-2">
                      <div class="min-w-0">
                        <div class="text-sm font-black text-slate-800 dark:text-white truncate">${window.escapeHtml(c.nome_fantasia || c.razao_social)}</div>
                        <div class="text-xs font-mono font-bold text-blue-700 dark:text-sky-400 mt-0.5">CNPJ: ${this.formatCnpj(c.cnpj) || 'Não informado'}</div>
                        <div class="text-[11px] text-slate-500 mt-1">
                          Plano <strong>${pl.label}</strong> (R$ ${pl.price.toFixed(2).replace('.', ',')}) &bull; ${uCount}/${pl.maxUsers >= 9999 ? '∞' : pl.maxUsers} usuários
                        </div>
                      </div>
                      <span class="px-2 py-0.5 rounded-full text-[10px] font-black shrink-0 ${ativo ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'}">
                        ${ativo ? 'LIBERADO' : 'BLOQUEADO'}
                      </span>
                    </div>
                    ${isSystemAdmin ? `
                      <div class="flex items-center gap-2 mt-2.5 pt-2 border-t border-slate-100 dark:border-slate-800">
                        <button type="button" onclick="event.stopPropagation(); saasModule.toggleCompanyAccess('${c.id}')" class="px-2.5 py-1 rounded-lg text-[10px] font-black cursor-pointer ${ativo ? 'bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200' : 'bg-emerald-600 hover:bg-emerald-700 text-white'}">
                          ${ativo ? '🔒 Bloquear CNPJ' : '🔓 Liberar Acesso CNPJ'}
                        </button>
                        <button type="button" onclick="event.stopPropagation(); saasModule.openChangePlanModal('${c.id}')" class="px-2.5 py-1 rounded-lg text-[10px] font-bold bg-slate-100 hover:bg-slate-200 text-slate-700 cursor-pointer">
                          Alterar Plano
                        </button>
                      </div>
                    ` : ''}
                  </div>
                `;
              }).join('')}
            </div>
          </div>

          <!-- Coluna Direita: N Usuários por CPF do CNPJ Selecionado -->
          <div class="lg:col-span-7 bg-white dark:bg-[#0c1527] rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xs overflow-hidden">
            ${selectedCompany ? `
              <div class="px-5 py-4 bg-slate-50 dark:bg-slate-900/60 border-b border-slate-200 dark:border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div class="text-xs font-black uppercase text-blue-700">Usuários do CNPJ ${this.formatCnpj(selectedCompany.cnpj) || selectedCompany.id}</div>
                  <div class="text-sm font-bold text-slate-800 dark:text-white">${window.escapeHtml(selectedCompany.nome_fantasia || selectedCompany.razao_social)}</div>
                  <div class="text-[11px] text-slate-500">
                    Plano <strong>${selectedPlan.label}</strong> &bull; Utilizando <strong>${usedSlots}</strong> de <strong>${maxSlots >= 9999 ? 'Ilimitados' : maxSlots}</strong> usuários
                  </div>
                </div>
                ${isMaster ? `
                  <button type="button" onclick="saasModule.openNewUserForCnpjModal('${selectedCompany.id}')" ${limitReached ? 'disabled' : ''} class="px-3.5 py-2 rounded-xl text-xs font-black shadow cursor-pointer ${limitReached ? 'bg-slate-200 text-slate-500 cursor-not-allowed' : 'bg-emerald-600 hover:bg-emerald-700 text-white'}">
                    ${limitReached ? 'Limite do Plano Atingido' : '+ Novo Usuário (CPF)'}
                  </button>
                ` : ''}
              </div>

              <div class="overflow-x-auto">
                <table class="w-full text-left text-xs">
                  <thead class="bg-slate-50/70 dark:bg-slate-900/40 text-[10px] uppercase text-slate-400 font-bold border-b border-slate-100">
                    <tr>
                      <th class="p-3">Operador / Nome</th>
                      <th class="p-3">CPF</th>
                      <th class="p-3">Perfil</th>
                      <th class="p-3">Status</th>
                      ${isMaster ? '<th class="p-3 text-right">Ações (Master)</th>' : ''}
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-slate-100 dark:divide-slate-800">
                    ${selectedUsers.length === 0 ? `<tr><td colspan="5" class="p-6 text-center text-slate-400">Nenhum usuário vinculado a este CNPJ.</td></tr>` : selectedUsers.map(u => {
                      const ativo = u.ativo !== false;
                      return `
                        <tr class="hover:bg-slate-50/80 dark:hover:bg-slate-800/30">
                          <td class="p-3">
                            <div class="font-bold text-slate-800 dark:text-white">${window.escapeHtml(u.operador || u.nome)}</div>
                            <div class="text-[11px] text-slate-400">${window.escapeHtml(u.email || u.login || '')}</div>
                          </td>
                          <td class="p-3 font-mono font-semibold text-slate-700 dark:text-slate-300">${this.formatCpf(u.cpf)}</td>
                          <td class="p-3">
                            <span class="px-2 py-0.5 rounded-full text-[10px] font-black bg-indigo-50 text-indigo-700 border border-indigo-200">${window.escapeHtml(u.role)}</span>
                          </td>
                          <td class="p-3">
                            <span class="px-2 py-0.5 rounded-full text-[10px] font-bold ${ativo ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'}">
                              ${ativo ? 'Ativo' : 'Bloqueado'}
                            </span>
                          </td>
                          ${isMaster ? `
                            <td class="p-3 text-right whitespace-nowrap">
                              ${u.role !== 'ADMIN' ? `
                                <button type="button" onclick="saasModule.toggleUserBlock('${u.id}')" class="px-2 py-1 rounded-lg text-[10px] font-bold border cursor-pointer mr-1 ${ativo ? 'bg-amber-50 text-amber-700 border-amber-200 hover:bg-amber-100' : 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100'}">
                                  ${ativo ? 'Bloquear' : 'Liberar'}
                                </button>
                                <button type="button" onclick="saasModule.deleteUser('${u.id}')" class="px-2 py-1 rounded-lg text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100 cursor-pointer">
                                  Excluir
                                </button>
                              ` : '<span class="text-[10px] text-slate-400">Protegido</span>'}
                            </td>
                          ` : ''}
                        </tr>
                      `;
                    }).join('')}
                  </tbody>
                </table>
              </div>
            ` : `<div class="p-8 text-center text-xs text-slate-400">Selecione uma empresa para gerenciar seus usuários.</div>`}
          </div>
        </div>

        <!-- Solicitações de Material da Produção -->
        ${materialRequests.length > 0 ? `
          <div class="bg-white dark:bg-[#0c1527] rounded-2xl border border-amber-200 dark:border-amber-900 p-4 shadow-xs">
            <h3 class="text-xs font-black uppercase text-amber-700 mb-2">📦 Solicitações de Material da Produção (${materialRequests.length})</h3>
            <div class="space-y-2">
              ${materialRequests.slice(0, 8).map(m => `
                <div class="p-2.5 rounded-xl bg-amber-50/60 border border-amber-100 flex items-center justify-between text-xs">
                  <div><strong>${window.escapeHtml(m.material)}</strong> (Qtd: ${window.escapeHtml(m.quantidade)}) &mdash; <span class="text-slate-500">por ${window.escapeHtml(m.autor)} em ${window.escapeHtml(m.data)}</span></div>
                  <button type="button" onclick="saasModule.resolveMaterialRequest('${m.id}')" class="px-2 py-1 rounded-lg bg-emerald-600 text-white text-[10px] font-bold cursor-pointer">Atendido ✓</button>
                </div>
              `).join('')}
            </div>
          </div>
        ` : ''}
      </div>
    `;
  },

  selectCompany(id) {
    this.selectedCnpjKey = id;
    this.render();
  },

  openNewCompanyModal() {
    const old = document.getElementById('saas-company-modal');
    if (old) old.remove();
    const html = `
      <div id="saas-company-modal" class="fixed inset-0 z-[75] bg-slate-950/60 backdrop-blur-xs flex items-center justify-center p-4">
        <div class="bg-white rounded-2xl max-w-lg w-full p-6 shadow-2xl border border-slate-200">
          <div class="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
            <h3 class="text-base font-black text-slate-800">🏢 Cadastrar Nova Empresa (Chave Primária: CNPJ)</h3>
            <button type="button" onclick="document.getElementById('saas-company-modal').remove()" class="text-slate-400 hover:text-slate-600 text-xl font-bold cursor-pointer">&times;</button>
          </div>
          <form onsubmit="saasModule.saveNewCompany(event)" class="space-y-3 text-xs">
            <div>
              <label class="block font-bold text-slate-700 mb-1">CNPJ (Somente CNPJ — Chave Primária) *</label>
              <input type="text" name="cnpj" required maxlength="18" placeholder="00.000.000/0001-00" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl font-mono font-bold">
            </div>
            <div>
              <label class="block font-bold text-slate-700 mb-1">Razão Social / Nome Fantasia *</label>
              <input type="text" name="nome_fantasia" required placeholder="Ex: Gráfica Modelo Ltda" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl">
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block font-bold text-slate-700 mb-1">WhatsApp *</label>
                <input type="text" name="celular_whatsapp" required placeholder="(69) 99999-0000" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl">
              </div>
              <div>
                <label class="block font-bold text-slate-700 mb-1">E-mail</label>
                <input type="email" name="email" placeholder="contato@empresa.com.br" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl">
              </div>
            </div>
            <div>
              <label class="block font-bold text-slate-700 mb-1">Plano Contratado *</label>
              <select name="plano_id" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl font-bold bg-slate-50">
                <option value="mensal">Mensal — R$ 99,00 (até 3 usuários)</option>
                <option value="semestral">Semestral — R$ 499,00 (até 6 usuários)</option>
                <option value="anual">Anual — R$ 899,00 (Usuários ilimitados)</option>
              </select>
            </div>
            <div class="pt-3 border-t border-slate-100 flex justify-end gap-2">
              <button type="button" onclick="document.getElementById('saas-company-modal').remove()" class="px-4 py-2 rounded-xl bg-slate-100 text-slate-700 font-bold cursor-pointer">Cancelar</button>
              <button type="submit" class="px-5 py-2 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-black cursor-pointer">Cadastrar Empresa &amp; Liberar CNPJ</button>
            </div>
          </form>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', html);
  },

  saveNewCompany(e) {
    e.preventDefault();
    const f = e.target;
    const cnpjRaw = f.cnpj.value;
    const cnpjClean = this.cleanDigits(cnpjRaw);
    if (!this.isValidCnpj(cnpjClean)) {
      alert('CNPJ inválido! Este ambiente aceita SOMENTE CNPJ válido de 14 dígitos.');
      return;
    }
    const existing = this.getCompanies();
    if (existing.some(c => this.cleanDigits(c.cnpj) === cnpjClean || String(c.id) === cnpjClean)) {
      alert('Já existe uma empresa cadastrada com este CNPJ!');
      return;
    }
    const plan = this.PLANS[f.plano_id.value] || this.PLANS.mensal;
    const expDate = new Date(Date.now() + plan.days * 86400000).toISOString().slice(0, 10);

    const tenant = {
      id: cnpjClean, // CNPJ como Chave Primária
      cnpj: this.formatCnpj(cnpjClean),
      razao_social: f.nome_fantasia.value.trim(),
      nome_fantasia: f.nome_fantasia.value.trim(),
      celular_whatsapp: f.celular_whatsapp.value.trim(),
      email: f.email.value.trim(),
      plano_id: plan.id,
      pacote_mensal: `Plano ${plan.label} (R$ ${plan.price.toFixed(2).replace('.', ',')})`,
      valor_plano: plan.price,
      limite_usuarios: plan.maxUsers,
      data_expiracao: expDate,
      ativo: true,
      logo_url: 'assets/grafsis-logo.png'
    };

    if (window.store && typeof window.store.saveTenant === 'function') {
      window.store.saveTenant(tenant);
    }
    document.getElementById('saas-company-modal')?.remove();
    this.selectedCnpjKey = tenant.id;
    this.render();
  },

  toggleCompanyAccess(companyId) {
    const companies = this.getCompanies();
    const comp = companies.find(c => c.id === companyId);
    if (!comp) return;
    comp.ativo = comp.ativo === false ? true : false;
    if (window.store && typeof window.store.saveTenant === 'function') {
      window.store.saveTenant(comp);
    }
    this.render();
  },

  openChangePlanModal(companyId) {
    const comp = this.getCompanies().find(c => c.id === companyId);
    if (!comp) return;
    const choice = prompt(
      `Alterar plano de ${comp.nome_fantasia}:\nDigite: mensal (R$ 99 / 3 usr), semestral (R$ 499 / 6 usr) ou anual (R$ 899 / ilimitado)`,
      comp.plano_id || 'mensal'
    );
    if (!choice) return;
    const pl = this.PLANS[choice.trim().toLowerCase()];
    if (!pl) {
      alert('Plano inválido. Use: mensal, semestral ou anual.');
      return;
    }
    comp.plano_id = pl.id;
    comp.pacote_mensal = `Plano ${pl.label} (R$ ${pl.price.toFixed(2).replace('.', ',')})`;
    comp.valor_plano = pl.price;
    comp.limite_usuarios = pl.maxUsers;
    comp.data_expiracao = new Date(Date.now() + pl.days * 86400000).toISOString().slice(0, 10);
    window.store?.saveTenant(comp);
    this.render();
  },

  openNewUserForCnpjModal(companyId) {
    const comp = this.getCompanies().find(c => c.id === companyId);
    if (!comp) return;
    const plan = this.getPlanInfo(comp);
    const currentCount = this.getUsersForCompany(comp).filter(u => u.role !== 'ADMIN').length;
    if (currentCount >= plan.maxUsers) {
      alert(`Limite do Plano ${plan.label} atingido (${plan.maxUsers} usuários). Faça upgrade do plano para adicionar mais usuários.`);
      return;
    }

    const old = document.getElementById('saas-user-modal');
    if (old) old.remove();
    const html = `
      <div id="saas-user-modal" class="fixed inset-0 z-[75] bg-slate-950/60 backdrop-blur-xs flex items-center justify-center p-4">
        <div class="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl border border-slate-200">
          <div class="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
            <div>
              <h3 class="text-base font-black text-slate-800">👤 Novo Usuário (CPF)</h3>
              <p class="text-[11px] text-slate-500">CNPJ: ${this.formatCnpj(comp.cnpj) || comp.id} &bull; ${currentCount}/${plan.maxUsers >= 9999 ? '∞' : plan.maxUsers}</p>
            </div>
            <button type="button" onclick="document.getElementById('saas-user-modal').remove()" class="text-slate-400 hover:text-slate-600 text-xl font-bold cursor-pointer">&times;</button>
          </div>
          <form onsubmit="saasModule.saveNewUserForCnpj(event, '${comp.id}')" class="space-y-3 text-xs">
            <div>
              <label class="block font-bold text-slate-700 mb-1">CPF do Usuário (11 dígitos) *</label>
              <input type="text" name="cpf" required maxlength="14" placeholder="000.000.000-00" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl font-mono font-bold">
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block font-bold text-slate-700 mb-1">Nome / Operador *</label>
                <input type="text" name="operador" required placeholder="Ex: Maria" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl">
              </div>
              <div>
                <label class="block font-bold text-slate-700 mb-1">Senha Inicial (4 dígitos)</label>
                <input type="text" name="senha" value="0000" maxlength="4" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl font-mono font-bold">
              </div>
            </div>
            <div>
              <label class="block font-bold text-slate-700 mb-1">E-mail (usado para recuperação de senha)</label>
              <input type="email" name="email" placeholder="usuario@empresa.com.br" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl">
            </div>
            <div>
              <label class="block font-bold text-slate-700 mb-1">Perfil de Acesso *</label>
              <select name="role" class="w-full px-3 py-2.5 border border-slate-300 rounded-xl font-bold bg-slate-50">
                <option value="PROPRIETARIO">1. Master (Proprietário) — bloqueia todos, exclui todos</option>
                <option value="GERENTE">2. Gerente — todos os setores</option>
                <option value="VENDAS">3. Vendas — vendas, financeiro e produção das suas vendas</option>
                <option value="FINANCEIRO">4. Financeiro — somente Contas a Pagar e Receber</option>
                <option value="PRODUCAO">5. Produção — O.S. sem valores, solicita material, vê estoque</option>
              </select>
            </div>
            <div class="pt-3 border-t border-slate-100 flex justify-end gap-2">
              <button type="button" onclick="document.getElementById('saas-user-modal').remove()" class="px-4 py-2 rounded-xl bg-slate-100 text-slate-700 font-bold cursor-pointer">Cancelar</button>
              <button type="submit" class="px-5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-black cursor-pointer">Cadastrar Usuário</button>
            </div>
          </form>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', html);
  },

  async saveNewUserForCnpj(e, companyId) {
    e.preventDefault();
    const f = e.target;
    const cpfClean = this.cleanDigits(f.cpf.value);
    if (cpfClean.length !== 11) {
      alert('Informe um CPF válido com 11 dígitos.');
      return;
    }
    const users = window.authModule.getUsers();
    const existingLocal = users.find(u => this.cleanDigits(u.cpf) === cpfClean);
    if (existingLocal) {
      const otherComp = this.getCompanies().find(c => String(c.id) === String(existingLocal.empresa_id));
      const compLabel = otherComp ? (otherComp.nome_fantasia || otherComp.razao_social) : (existingLocal.empresa_id || 'outra empresa');
      alert(`Acesso negado: Este CPF já está vinculado à empresa "${compLabel}".\nCada CPF só pode estar ligado a UMA única empresa no sistema.`);
      return;
    }

    // Verificação direta na base de dados Supabase (1 CPF = 1 Empresa)
    if (window.store && window.store.supabaseClient) {
      try {
        const { data: remoteUsers } = await window.store.supabaseClient
          .from('usuarios')
          .select('id, cpf, empresa_id');
        if (Array.isArray(remoteUsers)) {
          const conflict = remoteUsers.find(ru => this.cleanDigits(ru.cpf) === cpfClean);
          if (conflict) {
            alert(`Acesso negado (Base de Dados): Este CPF já está vinculado à empresa ID "${conflict.empresa_id || '001'}".\nCada CPF só pode estar ligado a UMA única empresa.`);
            return;
          }
        }
      } catch (err) {
        console.warn('[SaaS] Aviso ao validar CPF no Supabase:', err);
      }
    }

    const comp = this.getCompanies().find(c => c.id === companyId);
    const op = f.operador.value.trim();
    const senha = (f.senha.value || '0000').trim().slice(0, 4);

    const newUser = {
      id: (window.crypto && crypto.randomUUID) ? crypto.randomUUID() : 'usr-' + Date.now(),
      operador: op,
      nome: op,
      cpf: cpfClean,
      login: op.toLowerCase().replace(/[^a-z0-9]/g, '') + cpfClean.slice(-3),
      senha: senha,
      pin: senha,
      email: f.email.value.trim(),
      role: f.role.value,
      ativo: true,
      tentativas_senha_padrao: senha === '0000' ? 10 : 999,
      empresa_id: companyId,
      empresa_cnpj: comp ? this.cleanDigits(comp.cnpj) : companyId,
      data_cadastro: new Date().toISOString()
    };

    users.push(newUser);
    window.authModule.saveUsersLocal(users);
    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').upsert({
          id: newUser.id,
          operador: newUser.operador,
          nome: newUser.nome,
          cpf: newUser.cpf,
          login: newUser.login,
          senha: newUser.senha,
          pin: newUser.pin,
          email: newUser.email || null,
          role: newUser.role,
          ativo: newUser.ativo,
          tentativas_senha_padrao: newUser.tentativas_senha_padrao,
          empresa_id: newUser.empresa_id,
          data_cadastro: newUser.data_cadastro
        });
      } catch (err) {
        console.warn('[SaaS] Falha ao gravar usuário no Supabase:', err);
      }
    }
    document.getElementById('saas-user-modal')?.remove();
    this.render();
  },

  async toggleUserBlock(userId) {
    const users = window.authModule.getUsers();
    const u = users.find(x => x.id === userId);
    if (!u || u.role === 'ADMIN') return;
    u.ativo = u.ativo === false ? true : false;
    window.authModule.saveUsersLocal(users);
    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').update({ ativo: u.ativo }).eq('id', u.id);
      } catch (err) {
        console.warn('[SaaS] Falha ao atualizar status do usuário no Supabase:', err);
      }
    }
    this.render();
  },

  async deleteUser(userId) {
    if (!confirm('Excluir permanentemente este usuário?')) return;
    const users = window.authModule.getUsers().filter(x => x.id !== userId);
    window.authModule.saveUsersLocal(users);
    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').delete().eq('id', userId);
      } catch (err) {
        console.warn('[SaaS] Falha ao excluir usuário no Supabase:', err);
      }
    }
    this.render();
  },

  // Solicitação de Material (para perfil PRODUCAO)
  getMaterialRequests() {
    try { return JSON.parse(localStorage.getItem('grafsis_material_requests') || '[]'); } catch (e) { return []; }
  },

  openMaterialRequestModal() {
    const mat = prompt('Qual material/insumo deseja solicitar para a produção?\n(Ex: Bobina Lona 440g 1,60m, Filamento PLA Preto 1kg)');
    if (!mat || !mat.trim()) return;
    const qty = prompt('Quantidade desejada:', '1') || '1';
    const user = window.authModule?.getCurrentUser() || {};
    const list = this.getMaterialRequests();
    list.unshift({
      id: 'mat-' + Date.now(),
      material: mat.trim(),
      quantidade: qty.trim(),
      autor: user.operador || user.nome || 'Produção',
      data: new Date().toLocaleString('pt-BR')
    });
    localStorage.setItem('grafsis_material_requests', JSON.stringify(list));
    alert('Solicitação de material registrada e enviada para a gerência!');
  },

  resolveMaterialRequest(id) {
    const list = this.getMaterialRequests().filter(m => m.id !== id);
    localStorage.setItem('grafsis_material_requests', JSON.stringify(list));
    this.render();
  }
};
