import {useState, type FormEvent} from 'react';
import {Pencil, Plus, Search, ShieldCheck, UserRoundCheck, UserRoundX, Users} from 'lucide-react';
import {useApp} from '../context/AppContext';
import type {Role,User} from '../types';
import {Badge, Button, EmptyState, Field, Modal, PageHeader, Panel} from '../components/UI';
import {initials,labelRole} from '../utils/format';

type UserForm={nome:string;email:string;perfil:Role;registro:string;clienteId:string};
const empty:UserForm={nome:'',email:'',perfil:'tecnico',registro:'',clienteId:''};
export default function Team(){
  const {db,user,add,update,setUsuarioAtivo,notify}=useApp();
  const [modal,setModal]=useState<'new'|'edit'|null>(null);
  const [editing,setEditing]=useState<User|null>(null);
  const [saving,setSaving]=useState(false);
  const [temporary,setTemporary]=useState('');
  const [search,setSearch]=useState('');
  const [form,setForm]=useState<UserForm>(empty);
  if(user.perfil!=='admin')return <EmptyState title="Acesso restrito" description="Somente administradores gerenciam a equipe."/>;
  const rows=db.users.filter(u=>[u.nome,u.email,u.registro||''].join(' ').toLowerCase().includes(search.toLowerCase()));
  const fail=(err:unknown)=>notify(err instanceof Error?err.message:'Operação não realizada.');
  const startNew=()=>{setEditing(null);setForm(empty);setModal('new');};
  const startEdit=(u:User)=>{setEditing(u);setForm({nome:u.nome,email:u.email,perfil:u.perfil,registro:u.registro||'',clienteId:u.clienteId||''});setModal('edit');};
  const submit=async(e:FormEvent<HTMLFormElement>)=>{
    e.preventDefault();if(saving)return;
    if(form.perfil==='cliente'&&!form.clienteId)return notify('Vincule o usuário a um cliente ativo.');
    if(form.perfil==='tecnico'&&!form.registro.trim())return notify('Informe o registro do técnico.');
    setSaving(true);
    const data={...form,clienteId:form.perfil==='cliente'?form.clienteId:null,
      registro:form.perfil==='tecnico'?form.registro:null};
    try{
      if(modal==='edit'&&editing){await update('users',editing.id,data);}
      else{
        const created=await add('users','USR',data);
        const pwd=(created as User&{senhaTemporaria?:string}).senhaTemporaria;
        if(pwd)setTemporary(pwd);
      }
      setModal(null);setEditing(null);setForm(empty);
    }catch(err){fail(err);}finally{setSaving(false);}
  };
  const toggle=async(u:User)=>{
    const active=u.ativo!==false;
    if(!window.confirm(active?`Desativar acesso de ${u.nome}? Os registros existentes serão preservados.`:
      `Reativar o acesso de ${u.nome}?`))return;
    setSaving(true);try{await setUsuarioAtivo(u.id,!active);}catch(err){fail(err);}finally{setSaving(false);}
  };
  return <>
    <PageHeader eyebrow="ADMINISTRAÇÃO / EQUIPE" title="Equipe e acessos"
      subtitle="Edite usuários, altere perfis e vínculos e desative ou reative acessos."
      action={<Button icon={Plus} onClick={startNew}>Novo usuário</Button>}/>
    <div className="role-cards">
      <div><span className="role-icon"><ShieldCheck size={21}/></span><strong>{db.users.filter(u=>u.perfil==='admin'&&u.ativo!==false).length}</strong><small>Administradores ativos</small></div>
      <div><span className="role-icon"><Users size={21}/></span><strong>{db.users.filter(u=>u.perfil==='tecnico'&&u.ativo!==false).length}</strong><small>Técnicos ativos</small></div>
      <div><span className="role-icon"><Users size={21}/></span><strong>{db.users.filter(u=>u.perfil==='cliente'&&u.ativo!==false).length}</strong><small>Acessos de clientes ativos</small></div>
    </div>
    <Panel title="Usuários cadastrados" subtitle="Histórico preservado mesmo após a desativação"
      action={<span className="total-count">{rows.length} usuário(s)</span>}>
      <div className="table-controls"><label className="search-control"><Search size={18}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Buscar nome, e-mail ou registro"/></label></div>
      <div className="table-scroll"><table className="data-table"><thead><tr>
        <th>USUÁRIO</th><th>E-MAIL</th><th>PERFIL</th><th>REGISTRO / VÍNCULO</th><th>ACESSO</th><th>AÇÕES</th>
      </tr></thead><tbody>{rows.map(u=><tr key={u.id}>
        <td><div className="user-row"><span className="avatar table-avatar">{initials(u.nome)}</span>
          <div><strong className="table-main">{u.nome}</strong><small className="table-secondary">{u.id}</small></div></div></td>
        <td>{u.email}</td><td><Badge tone={u.perfil==='admin'?'blue':u.perfil==='tecnico'?'amber':'green'}>{labelRole[u.perfil]}</Badge></td>
        <td>{u.perfil==='cliente'?db.clients.find(c=>c.id===u.clienteId)?.nome||'Sem vínculo':u.registro||'—'}</td>
        <td><Badge tone={u.ativo===false?'red':'green'}>{u.ativo===false?'Inativo':'Ativo'}</Badge></td>
        <td><div style={{display:'flex',gap:8}}>
          <button className="row-action" title="Editar usuário" onClick={()=>startEdit(u)}><Pencil size={17}/></button>
          <button className="row-action" title={u.ativo===false?'Reativar acesso':'Desativar acesso'} disabled={saving||u.id===user.id}
            onClick={()=>void toggle(u)}>{u.ativo===false?<UserRoundCheck size={17}/>:<UserRoundX size={17}/>}</button>
        </div></td>
      </tr>)}</tbody></table></div>
    </Panel>
    {temporary&&<Modal title="Senha inicial do novo usuário" subtitle="Compartilhe somente com a pessoa autorizada."
      onClose={()=>setTemporary('')}><div className="form-stack"><strong className="table-main" style={{overflowWrap:'anywhere'}}>{temporary}</strong>
      <Button onClick={()=>{void navigator.clipboard?.writeText(temporary);notify('Senha copiada.');}}>Copiar senha</Button>
      <Button variant="secondary" onClick={()=>setTemporary('')}>Fechar</Button></div></Modal>}
    {modal&&<Modal title={modal==='new'?'Cadastrar usuário':'Editar usuário'}
      subtitle={modal==='new'?'Uma senha temporária será gerada para o primeiro acesso.':'Altere perfil ou vínculo. Histórico existente será preservado.'}
      wide onClose={()=>setModal(null)}><form className="form-grid" onSubmit={submit}>
        <Field className="full" label="Nome completo"><input required maxLength={120} value={form.nome} onChange={e=>setForm({...form,nome:e.target.value})}/></Field>
        <Field label="E-mail"><input type="email" required maxLength={180} value={form.email} onChange={e=>setForm({...form,email:e.target.value})}/></Field>
        <Field label="Perfil de acesso"><select value={form.perfil} onChange={e=>setForm({...form,perfil:e.target.value as Role,clienteId:''})}>
          <option value="tecnico">Técnico</option><option value="admin">Administrador</option><option value="cliente">Cliente</option></select></Field>
        {form.perfil==='tecnico'&&<Field className="full" label="Registro do técnico"><input required maxLength={120} value={form.registro} onChange={e=>setForm({...form,registro:e.target.value})}/></Field>}
        {form.perfil==='cliente'&&<Field className="full" label="Cliente / condomínio vinculado">
          <select required value={form.clienteId} onChange={e=>setForm({...form,clienteId:e.target.value})}>
            <option value="">Selecione um cliente</option>{db.clients.filter(c=>c.ativo!==false).map(c=><option key={c.id} value={c.id}>{c.nome}</option>)}
          </select><small>Este acesso visualizará somente dados do cliente selecionado.</small></Field>}
        <div className="form-actions full"><Button variant="secondary" onClick={()=>setModal(null)}>Cancelar</Button>
          <Button type="submit" disabled={saving}>{saving?'Salvando...':modal==='edit'?'Salvar usuário':'Cadastrar usuário'}</Button></div>
      </form></Modal>}
  </>;
}
