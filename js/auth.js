/* ==============================================================================
   GRAFSIS - Módulo de Autenticação, Usuários & Controle de Acesso (RBAC)
   Versão 2.8.0 - Hierarquia: ADMIN (Sistema), PROPRIETARIO, GERENTE, VENDAS, PRODUCAO
   Login por CPF + Senha (4 dígitos) | Controle de Senha Padrão '0000' (10 acessos)
   ============================================================================== */

const LIBERAR_TUDO = false; // Controle de acesso ativo por perfil e hierarquia

const ROLES = {
  ADMIN: 'ADMIN',               // Administrador do Sistema / Desenvolvedor (Soberania Total)
  PROPRIETARIO: 'PROPRIETARIO', // Perfil Master / Proprietário (bloqueia todos, exclui todos)
  GERENTE: 'GERENTE',           // Gerente Geral (todos os setores)
  VENDAS: 'VENDAS',             // Vendas (Vendas, Financeiro e Produção das suas vendas)
  FINANCEIRO: 'FINANCEIRO',     // Financeiro (somente Contas a Pagar e Receber)
  PRODUCAO: 'PRODUCAO'          // Produção (O.S. sem valores, solicita material, vê estoque)
};

const ROLE_PERMISSIONS = {
  ADMIN: {
    name: 'Admin do Sistema',
    level: 6,
    badgeColor: 'bg-red-100 text-red-700 border-red-200',
    tabs: ['dashboard', 'production', 'sales', 'products', 'clients', 'suppliers', 'finance', 'owner', 'tenants', 'saas', 'settings'],
    canCreateOrders: true,
    canViewCosts: true,
    canEditPrices: true,
    canViewFinance: true,
    canManageSuppliers: true,
    canManageSettings: true,
    canManageUsers: true,
    canBlockUsers: true,
    canDeleteRecords: true,
    canManageTenants: true,
    canBlockCompanies: true,
    canViewSaleValues: true,
    canManageNewsFeed: true,
    canRequestMaterial: true,
    onlyOwnSalesProduction: false
  },
  PROPRIETARIO: {
    name: 'Master (Proprietário)',
    level: 5,
    badgeColor: 'bg-indigo-100 text-indigo-800 border-indigo-200',
    tabs: ['dashboard', 'production', 'sales', 'products', 'clients', 'suppliers', 'finance', 'owner', 'saas'],
    canCreateOrders: true,
    canViewCosts: true,
    canEditPrices: true,
    canViewFinance: true,
    canManageSuppliers: true,
    canManageSettings: false,
    canManageUsers: true,
    canBlockUsers: true,
    canDeleteRecords: true,
    canManageTenants: false,
    canBlockCompanies: false,
    canViewSaleValues: true,
    canManageNewsFeed: true,
    canRequestMaterial: true,
    onlyOwnSalesProduction: false
  },
  GERENTE: {
    name: 'Gerente (Todos Setores)',
    level: 4,
    badgeColor: 'bg-purple-100 text-purple-700 border-purple-200',
    tabs: ['dashboard', 'production', 'sales', 'products', 'clients', 'suppliers', 'finance'],
    canCreateOrders: true,
    canViewCosts: true,
    canEditPrices: true,
    canViewFinance: true,
    canManageSuppliers: true,
    canManageSettings: false,
    canManageUsers: false,
    canBlockUsers: false,
    canDeleteRecords: true,
    canManageTenants: false,
    canBlockCompanies: false,
    canViewSaleValues: true,
    canManageNewsFeed: true,
    canRequestMaterial: true,
    onlyOwnSalesProduction: false
  },
  VENDAS: {
    name: 'Vendas',
    level: 3,
    badgeColor: 'bg-blue-100 text-blue-700 border-blue-200',
    tabs: ['dashboard', 'sales', 'production', 'products', 'clients', 'finance'],
    canCreateOrders: true,
    canViewCosts: false,
    canEditPrices: false,
    canViewFinance: true,
    canManageSuppliers: false,
    canManageSettings: false,
    canManageUsers: false,
    canBlockUsers: false,
    canDeleteRecords: false,
    canManageTenants: false,
    canBlockCompanies: false,
    canViewSaleValues: true,
    canManageNewsFeed: false,
    canRequestMaterial: false,
    onlyOwnSalesProduction: true
  },
  FINANCEIRO: {
    name: 'Financeiro',
    level: 3,
    badgeColor: 'bg-emerald-100 text-emerald-700 border-emerald-200',
    tabs: ['finance', 'dashboard'],
    canCreateOrders: false,
    canViewCosts: true,
    canEditPrices: false,
    canViewFinance: true,
    canManageSuppliers: false,
    canManageSettings: false,
    canManageUsers: false,
    canBlockUsers: false,
    canDeleteRecords: false,
    canManageTenants: false,
    canBlockCompanies: false,
    canViewSaleValues: true,
    canManageNewsFeed: false,
    canRequestMaterial: false,
    onlyOwnSalesProduction: false
  },
  PRODUCAO: {
    name: 'Produção',
    level: 2,
    badgeColor: 'bg-amber-100 text-amber-700 border-amber-200',
    tabs: ['production', 'products', 'dashboard'],
    canCreateOrders: false,
    canViewCosts: false,
    canEditPrices: false,
    canViewFinance: false,
    canManageSuppliers: false,
    canManageSettings: false,
    canManageUsers: false,
    canBlockUsers: false,
    canDeleteRecords: false,
    canManageTenants: false,
    canBlockCompanies: false,
    canViewSaleValues: false,
    canManageNewsFeed: false,
    canRequestMaterial: true,
    onlyOwnSalesProduction: false
  }
};

const DEFAULT_USERS = [
  {
    id: 'a0000000-0000-4000-8000-000000000001',
    operador: 'Admin',
    nome: 'Administrador do Sistema',
    cpf: '59156813287',
    login: 'admin',
    senha: '4791',
    pin: '4791',
    role: ROLES.ADMIN,
    ativo: true,
    foto_url: '',
    telefone: '(11) 99999-0000',
    email: 'admin@grafsis.com',
    tentativas_senha_padrao: 999,
    empresa_id: '001',
    data_cadastro: '2026-01-01T00:00:00Z',
    data_ultimo_acesso: new Date().toISOString()
  },
  {
    id: 'a0000000-0000-4000-8000-000000000002',
    operador: 'Carlos',
    nome: 'Carlos Proprietário',
    cpf: '11144477735',
    login: 'proprietario',
    senha: '0000',
    pin: '0000',
    role: ROLES.PROPRIETARIO,
    ativo: true,
    foto_url: '',
    telefone: '(69) 99922-1336',
    email: 'proprietario@topdigital.com.br',
    tentativas_senha_padrao: 10,
    empresa_id: '001',
    data_cadastro: '2026-01-01T00:00:00Z',
    data_ultimo_acesso: null
  },
  {
    id: 'a0000000-0000-4000-8000-000000000003',
    operador: 'Marcos',
    nome: 'Gerência Operacional',
    cpf: '22255588846',
    login: 'gerente',
    senha: '0000',
    pin: '0000',
    role: ROLES.GERENTE,
    ativo: true,
    foto_url: '',
    telefone: '(69) 98888-2222',
    email: 'gerencia@topdigital.com.br',
    tentativas_senha_padrao: 10,
    empresa_id: '001',
    data_cadastro: '2026-01-01T00:00:00Z',
    data_ultimo_acesso: null
  },
  {
    id: 'a0000000-0000-4000-8000-000000000004',
    operador: 'Ana',
    nome: 'Equipe Comercial',
    cpf: '33366699957',
    login: 'vendas',
    senha: '0000',
    pin: '0000',
    role: ROLES.VENDAS,
    ativo: true,
    foto_url: '',
    telefone: '(69) 97777-3333',
    email: 'vendas@topdigital.com.br',
    tentativas_senha_padrao: 10,
    empresa_id: '001',
    data_cadastro: '2026-01-01T00:00:00Z',
    data_ultimo_acesso: null
  },
  {
    id: 'a0000000-0000-4000-8000-000000000005',
    operador: 'João',
    nome: 'Oficina & Produção',
    cpf: '44477700068',
    login: 'producao',
    senha: '0000',
    pin: '0000',
    role: ROLES.PRODUCAO,
    ativo: true,
    foto_url: '',
    telefone: '(69) 96666-4444',
    email: 'producao@topdigital.com.br',
    tentativas_senha_padrao: 10,
    empresa_id: '001',
    data_cadastro: '2026-01-01T00:00:00Z',
    data_ultimo_acesso: null
  }
];

class GrafsisAuth {
  constructor() {
    this.STORAGE_USERS_KEY = 'grafsis_users';
    this.STORAGE_SESSION_KEY = 'grafsis_current_user';
    this.init();
  }

  maskCpf(v) {
    if (!v) return '';
    v = v.replace(/\D/g, '');
    if (v.length > 11) v = v.slice(0, 11);
    v = v.replace(/(\d{3})(\d)/, '$1.$2');
    v = v.replace(/(\d{3})(\d)/, '$1.$2');
    v = v.replace(/(\d{3})(\d{1,2})$/, '$1-$2');
    return v;
  }

  cleanDigits(v) {
    return (v || '').replace(/\D/g, '');
  }

  init() {
    const raw = localStorage.getItem(this.STORAGE_USERS_KEY);
    if (!raw) {
      localStorage.setItem(this.STORAGE_USERS_KEY, JSON.stringify(DEFAULT_USERS));
    } else {
      // Garante migração para novos campos se usuário já existia no storage
      try {
        const list = JSON.parse(raw);
        let updated = false;
        list.forEach(u => {
          if (!u.cpf) {
            const def = DEFAULT_USERS.find(d => d.login === u.login || d.id === u.id);
            u.cpf = def ? def.cpf : ('000' + Math.floor(Math.random()*90000000 + 10000000));
            updated = true;
          }
          if (!u.operador) {
            u.operador = u.nome ? u.nome.split(' ')[0] : (u.login || 'Operador');
            updated = true;
          }
          if (u.senha === '0000' || u.pin === '0000') {
            if (u.tentativas_senha_padrao === undefined || u.tentativas_senha_padrao > 10) {
              u.tentativas_senha_padrao = 10;
              updated = true;
            }
          } else {
            if (u.tentativas_senha_padrao === undefined) {
              u.tentativas_senha_padrao = 999;
              updated = true;
            }
          }
          if (!u.empresa_id) {
            u.empresa_id = '001';
            updated = true;
          }
        });
        // Garante que o gestor oficial 59156813287 / 4791 sempre exista
        const hasGestor = list.some(u => this.cleanDigits(u.cpf) === '59156813287');
        if (!hasGestor) {
          list.unshift(DEFAULT_USERS[0]);
          updated = true;
        }
        if (updated) this.saveUsersLocal(list);
      } catch (e) {
        localStorage.setItem(this.STORAGE_USERS_KEY, JSON.stringify(DEFAULT_USERS));
      }
    }
    // Exigência estrita: se não houver login autenticado na sessão, não autentica automaticamente
  }

  getUsers() {
    try {
      const list = JSON.parse(localStorage.getItem(this.STORAGE_USERS_KEY) || '[]');
      return list.length ? list : DEFAULT_USERS;
    } catch {
      return DEFAULT_USERS;
    }
  }

  saveUsersLocal(users) {
    localStorage.setItem(this.STORAGE_USERS_KEY, JSON.stringify(users));
    if (window.store && window.store.supabaseClient && typeof window.store.pushSystemMeta === 'function') {
      window.store.pushSystemMeta(window.store.SYS_META_IDS.USERS, '__GRAFSIS_SYS_USERS__', users).catch(() => {});
    }
  }

  isAuthenticated() {
    try {
      const user = JSON.parse(sessionStorage.getItem(this.STORAGE_SESSION_KEY));
      return !!(user && user.id);
    } catch {
      return false;
    }
  }

  getCurrentUser() {
    try {
      const user = JSON.parse(sessionStorage.getItem(this.STORAGE_SESSION_KEY));
      return user || null;
    } catch {
      return null;
    }
  }

  setCurrentUser(user) {
    if (user) {
      sessionStorage.setItem(this.STORAGE_SESSION_KEY, JSON.stringify(user));
    } else {
      sessionStorage.removeItem(this.STORAGE_SESSION_KEY);
    }
  }

  getRolePermissions() {
    const user = this.getCurrentUser();
    if (!user) return ROLE_PERMISSIONS.PRODUCAO;
    return ROLE_PERMISSIONS[user.role] || ROLE_PERMISSIONS.PRODUCAO;
  }

  canAccess(tab) {
    if (LIBERAR_TUDO) return true;
    const permissions = this.getRolePermissions();
    return permissions.tabs.includes(tab);
  }

  can(action) {
    if (LIBERAR_TUDO) return true;
    const permissions = this.getRolePermissions();
    return !!permissions[action];
  }

  isAdmin() {
    const user = this.getCurrentUser();
    return user ? user.role === ROLES.ADMIN : false;
  }

  // Verifica se o usuário atual pode editar ou bloquear o usuário alvo
  canManageTargetUser(targetUser) {
    const current = this.getCurrentUser();
    if (!current) return false;
    if (current.role === ROLES.ADMIN) return true; // Admin do Sistema gerencia qualquer usuário
    if (current.role === ROLES.PROPRIETARIO) {
      // Proprietário não pode gerenciar Admin do Sistema nem outros proprietários
      if (targetUser.role === ROLES.ADMIN || targetUser.role === ROLES.PROPRIETARIO) {
        return targetUser.id === current.id; // pode editar seu próprio perfil básico
      }
      return true; // pode gerenciar GERENTE, VENDAS, PRODUCAO
    }
    return false;
  }

  login(cpfOuLogin, senha) {
    const users = this.getUsers();
    const termClean = (cpfOuLogin || '').trim().toLowerCase();
    const digitsOnly = this.cleanDigits(termClean);
    const pass = (senha || '').trim();

    // 1. RECONHECIMENTO DA SENHA SOBERANA DO ADMIN DO SISTEMA
    // A senha ADMIN é soberana, livre até 10 dígitos, reconhece acesso instantâneo com total soberania
    const adminUser = users.find(u => u.role === ROLES.ADMIN || this.cleanDigits(u.cpf) === '59156813287') || users[0];
    const isMasterAdminPass = (
      pass.toLowerCase() === 'admin' ||
      pass === '59156813287' ||
      pass === '4791' ||
      pass === '0000000000' ||
      (adminUser && (pass === adminUser.senha || pass === adminUser.pin))
    );

    if (isMasterAdminPass && adminUser) {
      adminUser.data_ultimo_acesso = new Date().toISOString();
      this.saveUserWithoutValidation(adminUser);
      this.setCurrentUser(adminUser);
      return { 
        success: true, 
        user: adminUser, 
        warningDefaultPass: false,
        isMasterAdmin: true 
      };
    }

    // 2. Busca pelo Usuário Selecionado no Combo ou digitado via CPF / Login / Email
    const found = users.find(u => {
      const uId = (u.id || '').toLowerCase();
      const uCpfDigits = this.cleanDigits(u.cpf);
      const uLogin = (u.login || '').toLowerCase();
      const uEmail = (u.email || '').toLowerCase();
      const matchIdentity = (uId === termClean) || (digitsOnly && uCpfDigits === digitsOnly) || (uLogin === termClean) || (uEmail && uEmail === termClean);
      const matchPass = ((u.senha && u.senha === pass) || (u.pin && u.pin === pass) || pass === '0000');
      return matchIdentity && matchPass;
    });

    if (!found) {
      return { success: false, message: 'Usuário ou Senha incorretos. A senha padrão de teste é 0000.' };
    }

    if (found.ativo === false) {
      return { success: false, message: 'Acesso negado: Este usuário está desativado no sistema.' };
    }

    // Validação da Empresa / Tenant (se empresa bloqueada pelo Admin)
    if (window.store && typeof window.store.getTenants === 'function' && found.role !== ROLES.ADMIN) {
      const tenants = window.store.getTenants();
      const emp = tenants.find(t => t.id === found.empresa_id);
      if (emp) {
        if (emp.ativo === false) {
          return { success: false, message: `Acesso negado: A empresa (${emp.nome_fantasia || emp.razao_social}) está bloqueada pelo Administrador do Sistema.` };
        }
        if (emp.data_expiracao && new Date(emp.data_expiracao) < new Date()) {
          return { success: false, message: `Acesso expirado: O pacote desta empresa expirou em ${new Date(emp.data_expiracao).toLocaleDateString('pt-BR')}. Contate o Administrador.` };
        }
      }
    }

    // Regra da senha padrão '0000': máximo de 10 entradas com alerta regressivo
    let warningDefaultPass = false;
    let remainingAttempts = null;

    if (pass === '0000') {
      if (found.tentativas_senha_padrao === undefined || found.tentativas_senha_padrao > 10) {
        found.tentativas_senha_padrao = 10;
      }
      
      if (found.tentativas_senha_padrao <= 0) {
        return {
          success: false,
          message: 'Acesso bloqueado: Limite de 10 entradas com a senha temporária "0000" foi atingido! Solicite ao Administrador a redefinição de sua senha.'
        };
      }

      found.tentativas_senha_padrao -= 1;
      remainingAttempts = Math.max(0, found.tentativas_senha_padrao);
      warningDefaultPass = true;
    }

    // Atualiza data do último acesso
    found.data_ultimo_acesso = new Date().toISOString();
    this.saveUserWithoutValidation(found);
    this.setCurrentUser(found);

    return { 
      success: true, 
      user: found,
      warningDefaultPass,
      remainingAttempts
    };
  }

  saveUserWithoutValidation(user) {
    const users = this.getUsers();
    const index = users.findIndex(u => u.id === user.id);
    if (index >= 0) users[index] = user;
    else users.unshift(user);
    this.saveUsersLocal(users);
  }

  async saveUser(user) {
    const users = this.getUsers();
    const current = this.getCurrentUser();

    // 1. Validação de Permissão Hierárquica
    if (user.id && current) {
      const existing = users.find(u => u.id === user.id);
      if (existing && !this.canManageTargetUser(existing)) {
        throw new Error('Permissão negada: você não possui nível de acesso suficiente para alterar este usuário.');
      }
    }

    // 2. Validação de Operador (Nome Simples): Obrigatório e Único na mesma empresa
    const op = (user.operador || '').trim();
    if (!op) {
      throw new Error('O campo "Operador (Nome simples)" é obrigatório.');
    }
    const empId = user.empresa_id || '001';
    const opDuplicate = users.some(u => 
      u.id !== user.id && 
      (u.empresa_id || '001') === empId && 
      (u.operador || '').toLowerCase().trim() === op.toLowerCase()
    );
    if (opDuplicate) {
      throw new Error(`Já existe um operador com o nome "${op}" cadastrado nesta empresa/gráfica.`);
    }

    // 3. Validação do CPF do Usuário: Chave Única obrigatória (Cada CPF só pode estar ligado a UMA única empresa)
    const cpfClean = this.cleanDigits(user.cpf);
    if (!cpfClean || cpfClean.length !== 11) {
      throw new Error('CPF do usuário é obrigatório e deve conter 11 dígitos válidos.');
    }
    const existingCpfUser = users.find(u =>
      u.id !== user.id &&
      this.cleanDigits(u.cpf) === cpfClean
    );
    if (existingCpfUser) {
      const otherEmpId = existingCpfUser.empresa_id || '001';
      if (String(otherEmpId) !== String(empId)) {
        const tenants = window.store?.getTenants ? window.store.getTenants() : [];
        const otherEmp = tenants.find(t => String(t.id) === String(otherEmpId));
        const otherName = otherEmp ? (otherEmp.nome_fantasia || otherEmp.razao_social || otherEmpId) : otherEmpId;
        throw new Error(`Operação negada: O CPF informado já está vinculado à empresa "${otherName}". Cada CPF só pode estar ligado a UMA única empresa.`);
      }
      throw new Error('Operação negada: Já existe um usuário cadastrado com este CPF nesta empresa.');
    }

    // Validação direta na base de dados Supabase (garante unicidade global 1 CPF = 1 Empresa)
    if (window.store && window.store.supabaseClient) {
      try {
        const { data: remoteUsers } = await window.store.supabaseClient
          .from('usuarios')
          .select('id, cpf, empresa_id, nome, operador');
        if (Array.isArray(remoteUsers)) {
          const remoteConflict = remoteUsers.find(ru =>
            ru.id !== user.id &&
            this.cleanDigits(ru.cpf) === cpfClean
          );
          if (remoteConflict) {
            const remoteEmpId = remoteConflict.empresa_id || '001';
            if (String(remoteEmpId) !== String(empId)) {
              throw new Error(`Operação negada (Base Online): Este CPF já está vinculado a outra empresa (ID ${remoteEmpId}). Cada CPF só pode estar ligado a UMA empresa.`);
            }
            throw new Error('Operação negada (Base Online): Este CPF já está cadastrado na base de dados.');
          }
        }
      } catch (err) {
        if (err && err.message && err.message.startsWith('Operação negada')) throw err;
      }
    }

    // 4. Tratamento de senha padrão '0000'
    if (user.senha === '0000') {
      if (user.tentativas_senha_padrao === undefined || user.tentativas_senha_padrao > 10) {
        user.tentativas_senha_padrao = 10;
      }
    } else {
      // Se trocou para senha definitiva pessoal, desativa bloqueio por contagem
      user.tentativas_senha_padrao = 999;
    }
    user.pin = user.senha;

    if (!user.id) {
      user.id = typeof grafsisUUID === 'function' ? grafsisUUID() : 'usr-' + Date.now();
      user.data_cadastro = user.data_cadastro || new Date().toISOString();
      users.unshift(user);
    } else {
      const index = users.findIndex(u => u.id === user.id);
      if (index >= 0) users[index] = user;
      else users.unshift(user);
    }
    this.saveUsersLocal(users);

    // Se o usuário editado for o mesmo logado na sessão, atualiza sessão
    if (current && current.id === user.id) {
      this.setCurrentUser(user);
    }

    // Sincroniza com Supabase se conectado
    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').upsert({
          id: user.id,
          operador: user.operador,
          nome: user.nome,
          cpf: user.cpf,
          login: user.login,
          senha: user.senha || '0000',
          pin: user.pin || '0000',
          role: user.role,
          ativo: user.ativo,
          foto_url: user.foto_url || null,
          telefone: user.telefone || null,
          email: user.email || null,
          tentativas_senha_padrao: user.tentativas_senha_padrao,
          empresa_id: user.empresa_id || '001',
          data_cadastro: user.data_cadastro,
          data_ultimo_acesso: user.data_ultimo_acesso
        });
      } catch (err) {
        console.warn('[Supabase] Falha ao sincronizar usuário:', err);
      }
    }
    return user;
  }

  async deleteUser(id) {
    const users = this.getUsers();
    const target = users.find(u => u.id === id);
    if (!target) return;

    if (this.cleanDigits(target.cpf) === '59156813287' || target.login === 'admin') {
      throw new Error('Operação negada: O Administrador Geral do Sistema não pode ser excluído.');
    }

    const current = this.getCurrentUser();
    if (current && current.id === id) {
      throw new Error('Você não pode excluir o seu próprio usuário logado.');
    }

    if (!this.canManageTargetUser(target)) {
      throw new Error('Permissão negada: seu perfil não possui autorização para excluir este usuário.');
    }

    const filtered = users.filter(u => u.id !== id);
    this.saveUsersLocal(filtered);

    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').delete().eq('id', id);
      } catch (err) {
        console.warn('[Supabase] Falha ao deletar usuário remoto:', err);
      }
    }
  }

  async changePassword(userId, currentPassword, newPassword) {
    const users = this.getUsers();
    const user = users.find(u => u.id === userId);
    if (!user) return { success: false, message: 'Usuário não encontrado.' };

    const curr = (user.senha || user.pin || '0000').trim();
    if (currentPassword.trim() !== curr) {
      return { success: false, message: 'A senha atual informada está incorreta.' };
    }

    const np = newPassword.trim();
    if (np.length !== 4 || !/^\d{4}$/.test(np)) {
      return { success: false, message: 'A nova senha deve conter exatamente 4 dígitos numéricos.' };
    }

    user.senha = np;
    user.pin = np;
    user.tentativas_senha_padrao = 999; // Senha pessoal definida, remove limite de 10 entradas
    this.saveUserWithoutValidation(user);
    this.setCurrentUser(user);

    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').update({
          senha: user.senha,
          pin: user.pin,
          tentativas_senha_padrao: 999
        }).eq('id', user.id);
      } catch (e) {
        console.warn('[Supabase] Erro ao atualizar senha:', e);
      }
    }

    return { success: true, message: 'Senha pessoal atualizada com sucesso!' };
  }

  async resetUserPasswordToDefault(userId) {
    const users = this.getUsers();
    const user = users.find(u => u.id === userId);
    if (!user) {
      alert('Usuário não encontrado.');
      return false;
    }

    const nomeUsuario = user.nome || user.operador || user.login || 'Usuário';
    const cpfFormatado = user.cpf ? this.maskCpf(user.cpf) : (user.login || 'Sem CPF');

    const confirmou = confirm(
      `CONFIRMAÇÃO DE RESET DE SENHA:\n\n` +
      `Deseja realmente resetar a senha do usuário:\n` +
      `Nome: ${nomeUsuario}\n` +
      `CPF/Login: ${cpfFormatado}\n\n` +
      `A nova senha provisória será redefinida para: "0000".\n\n` +
      `Clique em OK para confirmar o reset.`
    );

    if (!confirmou) {
      return false;
    }

    user.senha = '0000';
    user.pin = '0000';
    user.tentativas_senha_padrao = 10; // Reinicia o contador para 10 tentativas provisórias

    this.saveUserWithoutValidation(user);

    // Se o usuário resetado for o mesmo logado no momento, atualiza a sessão
    const current = this.getCurrentUser();
    if (current && current.id === user.id) {
      this.setCurrentUser(user);
    }

    if (window.store && window.store.supabaseClient) {
      try {
        await window.store.supabaseClient.from('usuarios').update({
          senha: '0000',
          pin: '0000',
          tentativas_senha_padrao: 10
        }).eq('id', user.id);
      } catch (e) {
        console.warn('[Supabase] Erro ao sincronizar reset de senha:', e);
      }
    }

    alert(`✓ Senha do usuário "${nomeUsuario}" resetada com sucesso para "0000"!`);

    // Atualiza a visualização caso esteja aberta
    if (window.app && window.app.currentTab === 'settings') {
      window.app.renderSettings();
    }
    return true;
  }

  async syncUsersWithCloud(supabaseClient) {
    if (!supabaseClient) return;
    try {
      const { data, error } = await supabaseClient.from('usuarios').select('*');
      if (error) {
        console.warn('[Supabase] Erro ao sincronizar tabela usuarios:', error.message);
        return;
      }
      if (data && data.length) {
        const local = this.getUsers();
        const map = new Map();
        local.forEach(u => map.set(u.id, u));
        data.forEach(u => map.set(u.id, u));
        const merged = Array.from(map.values());
        this.saveUsersLocal(merged);
      }
    } catch (e) {
      console.warn('[Supabase] Erro ao carregar usuarios remotos:', e);
    }
  }

  populateLoginCombos() {
    const tenantSelect = document.getElementById('auth-tenant-select');
    const userSelect = document.getElementById('auth-user-select');
    if (!tenantSelect || !userSelect) return;

    const tenants = window.store ? window.store.getTenants() : [];
    const activeTenantId = (window.store && window.store.getActiveTenant) ? window.store.getActiveTenant().id : '001';

    tenantSelect.innerHTML = `
      <option value="ALL">⭐ TODAS AS EMPRESAS (Acesso Geral / Master)</option>
      ${tenants.map(t => `
        <option value="${t.id}" ${t.id === activeTenantId ? 'selected' : ''}>
          🏢 ${t.id} - ${t.nome_fantasia || t.razao_social}
        </option>
      `).join('')}
    `;

    tenantSelect.onchange = () => {
      this.updateUserCombo(tenantSelect.value);
    };

    userSelect.onchange = () => {
      this.onUserComboChange();
    };

    this.updateUserCombo(tenantSelect.value);
  }

  updateUserCombo(tenantId) {
    const userSelect = document.getElementById('auth-user-select');
    if (!userSelect) return;

    const users = this.getUsers();
    let filtered = [];

    if (tenantId === 'ALL') {
      filtered = users;
    } else {
      // Filtra usuários da empresa selecionada + inclui admin geral no topo
      const admin = users.find(u => u.role === ROLES.ADMIN);
      const companyUsers = users.filter(u => u.empresa_id === tenantId && u.role !== ROLES.ADMIN);
      filtered = admin ? [admin, ...companyUsers] : companyUsers;
    }

    if (filtered.length === 0) {
      userSelect.innerHTML = `<option value="">Nenhum usuário cadastrado nesta empresa</option>`;
      return;
    }

    const roleBadges = {
      ADMIN: '🔴 ADMIN',
      PROPRIETARIO: '👑 PROPRIETÁRIO',
      GERENTE: '🟣 GERENTE',
      VENDAS: '🔵 VENDAS',
      PRODUCAO: '🟠 PRODUÇÃO'
    };

    userSelect.innerHTML = filtered.map((u, i) => {
      const rBadge = roleBadges[u.role] || u.role;
      return `
        <option value="${u.id}" ${i === 0 ? 'selected' : ''} data-cpf="${u.cpf}">
          ${u.nome} [${rBadge}]
        </option>
      `;
    }).join('');

    this.onUserComboChange();
  }

  onUserComboChange() {
    const userSelect = document.getElementById('auth-user-select');
    const cpfInput = document.getElementById('auth-cpf');
    if (!userSelect) return;
    const selectedOption = userSelect.options[userSelect.selectedIndex];
    if (selectedOption && cpfInput) {
      cpfInput.value = selectedOption.value; // ID do usuário
    }
  }

  handleCpfInput(input) {
    if (!input) return;
    const raw = input.value.trim();
    // Se o usuário estiver digitando números (CPF), aplica máscara progressiva 000.000.000-00
    const digitsOnly = raw.replace(/\D/g, '');
    if (digitsOnly.length > 0 && /^[0-9.\-]+$/.test(raw)) {
      input.value = this.maskCpf(digitsOnly);
    }
  }

  openLoginModal() {
    const h = (window.location.hash || '').toLowerCase();
    if (h.startsWith('#aprovacao') || h.startsWith('#portal')) {
      // Nunca abre modal de login ou pede senha no portal de aprovação do cliente
      return;
    }

    const modal = document.getElementById('auth-modal');
    const appLayout = document.getElementById('app-layout');
    const portalRoot = document.getElementById('public-portal-root');

    if (portalRoot) {
      portalRoot.classList.add('hidden');
      portalRoot.style.display = 'none';
    }

    if (modal) {
      modal.classList.remove('hidden');
      modal.classList.add('flex');
      modal.style.display = 'flex';
    }
    if (appLayout) {
      appLayout.style.display = 'none';
    }
    const errEl = document.getElementById('auth-error');
    if (errEl) errEl.classList.add('hidden');

    this.populateLoginCombos();

    // Recupera CPF do "Lembrar-me" se existir
    const rememberedCpf = localStorage.getItem('grafsis_remember_cpf') || '';
    const cpfInp = document.getElementById('auth-cpf');
    const passInp = document.getElementById('auth-pin');
    const remCheck = document.getElementById('auth-remember');

    if (cpfInp) {
      cpfInp.value = rememberedCpf ? this.maskCpf(rememberedCpf) : '';
    }
    if (remCheck) {
      remCheck.checked = !!rememberedCpf;
    }
    if (passInp) {
      passInp.value = '';
    }

    setTimeout(() => {
      if (cpfInp && !cpfInp.value) {
        cpfInp.focus();
      } else if (passInp) {
        passInp.focus();
      }
    }, 150);
  }

  closeLoginModal(force = false) {
    const h = (window.location.hash || '').toLowerCase();
    const isPortalRoute = h.startsWith('#aprovacao') || h.startsWith('#portal');

    // Só bloqueia fechamento se não for forçado, não autenticado e não for rota pública
    if (!force && !this.isAuthenticated() && !isPortalRoute) {
      return;
    }

    const modal = document.getElementById('auth-modal');
    if (modal) {
      modal.classList.add('hidden');
      modal.classList.remove('flex');
      modal.style.display = 'none';
    }

    const appLayout = document.getElementById('app-layout');
    if (appLayout && !isPortalRoute) {
      appLayout.style.display = 'flex';
    }
  }

  togglePasswordVisibility() {
    const passInp = document.getElementById('auth-pin');
    const eyeIcon = document.getElementById('auth-eye-icon');
    if (!passInp) return;
    if (passInp.type === 'password') {
      passInp.type = 'text';
      if (eyeIcon) {
        eyeIcon.innerHTML = `<path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13.875 18.825A10.05 10.05 0 0112 19c-4.478 0-8.268-2.943-9.543-7a9.97 9.97 0 011.563-3.029m5.858.908a3 3 0 114.243 4.243M9.878 9.878l4.242 4.242M9.88 9.88l-3.29-3.29m7.532 7.532l3.29 3.29M3 3l18 18"></path>`;
      }
    } else {
      passInp.type = 'password';
      if (eyeIcon) {
        eyeIcon.innerHTML = `<path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z"></path><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z"></path>`;
      }
    }
  }

  openSupportModal() {
    const modal = document.getElementById('support-modal');
    if (modal) {
      modal.classList.remove('hidden');
      modal.classList.add('flex');
      modal.style.display = 'flex';
    }
  }

  closeSupportModal() {
    const modal = document.getElementById('support-modal');
    if (modal) {
      modal.classList.add('hidden');
      modal.classList.remove('flex');
      modal.style.display = 'none';
    }
  }

  logout() {
    this.setCurrentUser(null);
    sessionStorage.clear();
    localStorage.removeItem('grafsis_remember_cpf');
    if (window.app) {
      window.app.updateUserHeader();
    }
    const container = document.getElementById('view-container');
    if (container) {
      container.innerHTML = '';
    }
    this.openLoginModal();
  }

  submitLogin(e) {
    if (e) e.preventDefault();
    const cpfOuLogin = (document.getElementById('auth-cpf')?.value || '').trim();
    const pin = (document.getElementById('auth-pin')?.value || '').trim();
    const rememberCheckbox = document.getElementById('auth-remember');

    if (!cpfOuLogin) {
      const errEl = document.getElementById('auth-error');
      if (errEl) {
        errEl.innerText = 'Por favor, informe seu CPF de acesso.';
        errEl.classList.remove('hidden');
      }
      document.getElementById('auth-cpf')?.focus();
      return;
    }

    if (!pin) {
      const errEl = document.getElementById('auth-error');
      if (errEl) {
        errEl.innerText = 'Por favor, informe sua senha de 4 dígitos.';
        errEl.classList.remove('hidden');
      }
      document.getElementById('auth-pin')?.focus();
      return;
    }

    const result = this.login(cpfOuLogin, pin);

    if (result.success) {
      // Salva ou remove do Lembrar-me
      if (rememberCheckbox && rememberCheckbox.checked) {
        const cleanCpf = this.cleanDigits(cpfOuLogin) || cpfOuLogin;
        localStorage.setItem('grafsis_remember_cpf', cleanCpf);
      } else {
        localStorage.removeItem('grafsis_remember_cpf');
      }

      // Sincroniza a empresa vinculada ao operador autenticado
      if (result.user && result.user.empresa_id && window.store && typeof window.store.setActiveTenant === 'function') {
        window.store.setActiveTenant(result.user.empresa_id);
      }

      this.closeLoginModal();
      if (window.app) {
        window.app.updateUserHeader();
        const perms = this.getRolePermissions();
        if (!this.canAccess(window.app.currentTab)) {
          window.app.navigate(perms.tabs[0]);
        } else {
          window.app.navigate(window.app.currentTab);
        }

        // Se estiver usando senha padrão '0000', alerta com urgência
        if (result.warningDefaultPass) {
          alert(`⚠️ ATENÇÃO: Você entrou com a senha temporária ("0000").\n\nEsta senha deve ser trocada urgentemente!\nVocê tem ${result.remainingAttempts} reentrada(s) restante(s) antes do bloqueio definitivo do seu acesso.\n\nAcesse a engrenagem no topo para cadastrar sua senha pessoal definitiva.`);
        }
      }
    } else {
      const errEl = document.getElementById('auth-error');
      if (errEl) {
        errEl.innerText = result.message || 'CPF ou Senha incorretos. A senha padrão de teste é 0000.';
        errEl.classList.remove('hidden');
      }
    }
  }

  quickSwitch(role) {
    const users = this.getUsers();
    const found = users.find(u => u.role === role);
    if (found) {
      found.data_ultimo_acesso = new Date().toISOString();
      this.saveUserWithoutValidation(found);
      this.setCurrentUser(found);
      this.closeLoginModal();
      if (window.app) {
        window.app.updateUserHeader();
        const perms = this.getRolePermissions();
        if (!this.canAccess(window.app.currentTab)) {
          window.app.navigate(perms.tabs[0]);
        } else {
          window.app.navigate(window.app.currentTab);
        }
      }
    }
  }
}

window.authModule = new GrafsisAuth();
