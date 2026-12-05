import {useState, type FormEvent} from 'react';
import {Building2, Pencil, Plus, Search, Trash2, Undo2, Users} from 'lucide-react';
import {useApp} from '../context/AppContext';
import type {Client, CompleteClientInput} from '../types';
import {Badge, Button, EmptyState, Field, Modal, PageHeader, Panel} from '../components/UI';

type ClientFields = Omit<Client,'id'|'ativo'>;
const emptyClient:ClientFields={nome:'',documento:'',contato:'',email:'',telefone:''};
const emptyElevator=()=>({identificacao:'',marca:'',modelo:''});
const initialComplete=():CompleteClientInput=>({
  cliente:{...emptyClient},
  predio:{nome:'',endereco:'',nomeResponsavel:''},
  elevadores:[emptyElevator()],
});

export default function Clients(){
  const {db,user,addClientCompleto,update,setClienteAtivo,notify}=useApp();
  const [modal,setModal]=useState<'new'|'edit'|null>(null);
  const [form,setForm]=useState<CompleteClientInput>(initialComplete);
  const [editing,setEditing]=useState<Client|null>(null);
  const [editForm,setEditForm]=useState<ClientFields>(emptyClient);
  const [search,setSearch]=useState('');
  const [showArchived,setShowArchived]=useState(false);
  const [saving,setSaving]=useState(false);
  if(user.perfil!=='admin')return <EmptyState title="Acesso restrito" description="Somente administradores podem gerenciar clientes."/>;
  const rows=db.clients.filter(c=>(showArchived||c.ativo!==false)&&
    [c.nome,c.contato,c.documento].join(' ').toLowerCase().includes(search.toLowerCase()));
  const error=(e:unknown)=>notify(e instanceof Error?e.message:'Não foi possível concluir a operação.');
  const newClient=()=>{setForm(initialComplete());setModal('new');};
  const editClient=(c:Client)=>{
    setEditing(c);setEditForm({nome:c.nome,documento:c.documento,contato:c.contato,email:c.email,telefone:c.telefone});
    setModal('edit');
  };
  const setQuantity=(amount:number)=>{
    const n=Math.max(1,Math.min(20,amount||1));
    setForm(p=>({...p,elevadores:Array.from({length:n},(_,i)=>p.elevadores[i]||emptyElevator())}));
  };
  const submitNew=async(e:FormEvent<HTMLFormElement>)=>{
    e.preventDefault();if(saving)return;
    if(form.elevadores.some(x=>!x.identificacao.trim()||!x.marca.trim()||!x.modelo.trim()))
      return notify('Preencha identificação, marca e modelo de todos os elevadores.');
    const ids=form.elevadores.map(x=>x.identificacao.trim().toLowerCase());
    if(new Set(ids).size!==ids.length)return notify('Cada elevador deve ter uma identificação diferente dentro do prédio.');
    setSaving(true);
    try{await addClientCompleto(form);setModal(null);setForm(initialComplete());}
    catch(err){error(err);}finally{setSaving(false);}
  };
  const submitEdit=async(e:FormEvent<HTMLFormElement>)=>{
    e.preventDefault();if(saving||!editing)return;
    setSaving(true);
    try{await update('clients',editing.id,editForm);setModal(null);setEditing(null);}
    catch(err){error(err);}finally{setSaving(false);}
  };
  const toggle=async(c:Client)=>{
    const active=c.ativo!==false;
    if(!window.confirm(active
      ?`Desativar ${c.nome}? O acesso dos usuários vinculados será bloqueado; os históricos serão preservados.`
      :`Reativar ${c.nome}?`))return;
    setSaving(true);
    try{await setClienteAtivo(c.id,!active);}catch(err){error(err);}finally{setSaving(false);}
  };
  const clientFields=(data:ClientFields,set:(next:ClientFields)=>void)=><>
    <Field className="full" label="Nome / razão social"><input required maxLength={160} value={data.nome} onChange={e=>set({...data,nome:e.target.value})}/></Field>
    <Field label="CPF / CNPJ"><input required maxLength={40} value={data.documento} onChange={e=>set({...data,documento:e.target.value})}/></Field>
    <Field label="Contato / responsável"><input required maxLength={140} value={data.contato} onChange={e=>set({...data,contato:e.target.value})}/></Field>
    <Field label="E-mail"><input type="email" required maxLength={180} value={data.email} onChange={e=>set({...data,email:e.target.value})}/></Field>
    <Field label="Telefone"><input required maxLength={40} value={data.telefone} onChange={e=>set({...data,telefone:e.target.value})}/></Field>
  </>;
  return <>
    <PageHeader eyebrow="CADASTROS / CLIENTES" title="Clientes e condomínios"
      subtitle="Cadastre o cliente, o endereço de seu prédio e todos os elevadores de uma vez."
      action={<Button icon={Plus} onClick={newClient}>Cadastrar cliente</Button>}/>
    <Panel title="Clientes cadastrados" subtitle="Cadastros ativos e, se solicitado, clientes arquivados"
      action={<span className="total-count">{rows.length} cliente(s)</span>}>
      <div className="table-controls">
        <label className="search-control"><Search size={18}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Buscar cliente ou responsável"/></label>
        <label className="help-text"><input type="checkbox" checked={showArchived} onChange={e=>setShowArchived(e.target.checked)}/> Mostrar desativados</label>
      </div>
      {rows.length?<div className="table-scroll"><table className="data-table"><thead><tr>
        <th>CLIENTE</th><th>CONTATO</th><th>DOCUMENTO</th><th>PRÉDIOS / ELEVADORES</th><th>STATUS</th><th>AÇÕES</th>
      </tr></thead><tbody>{rows.map(c=>{
        const buildings=db.buildings.filter(b=>b.clienteId===c.id);
        const count=db.elevators.filter(x=>buildings.some(b=>b.id===x.predioId)).length;
        return <tr key={c.id}>
          <td><strong className="table-main">{c.nome}</strong><small className="table-secondary">{c.id}</small></td>
          <td>{c.contato}<small className="table-secondary">{c.telefone}</small></td>
          <td>{c.documento}</td>
          <td><span className="count-pill"><Building2 size={14}/>{buildings.length} prédio(s) • {count} elevador(es)</span></td>
          <td><Badge tone={c.ativo===false?'red':'green'}>{c.ativo===false?'Desativado':'Ativo'}</Badge></td>
          <td><div style={{display:'flex',gap:8}}>
            <button className="row-action" title="Editar cliente" aria-label={`Editar ${c.nome}`} onClick={()=>editClient(c)}><Pencil size={17}/></button>
            <button className="row-action" disabled={saving} title={c.ativo===false?'Reativar cliente':'Desativar cliente'} onClick={()=>void toggle(c)}>
              {c.ativo===false?<Undo2 size={17}/>:<Trash2 size={17}/>}</button>
          </div></td>
        </tr>;
      })}</tbody></table></div>:<EmptyState icon={Users} title="Nenhum cliente encontrado"/>}
    </Panel>
    {modal==='new'&&<Modal title="Cadastrar cliente, prédio e elevadores"
      subtitle="O sistema salva todos os registros juntos; se houver erro, nenhuma parte fica incompleta."
      wide onClose={()=>setModal(null)}>
      <form className="form-grid" onSubmit={submitNew}>
        <div className="full"><strong>1. Dados do cliente</strong></div>
        {clientFields(form.cliente,data=>setForm(p=>({...p,cliente:data})))}
        <div className="full"><strong>2. Prédio e endereço</strong></div>
        <Field className="full" label="Nome do prédio"><input required maxLength={160} value={form.predio.nome}
          onChange={e=>setForm(p=>({...p,predio:{...p.predio,nome:e.target.value}}))} placeholder="Ex.: Residencial Aurora"/></Field>
        <Field className="full" label="Endereço completo (rua, número, bairro, cidade e UF)"><input required maxLength={300}
          value={form.predio.endereco} onChange={e=>setForm(p=>({...p,predio:{...p.predio,endereco:e.target.value}}))}
          placeholder="Ex.: Rua das Flores, 100, Centro, Rio de Janeiro - RJ"/></Field>
        <Field className="full" label="Nome do síndico ou responsável administrativo"><input required maxLength={160}
          value={form.predio.nomeResponsavel} onChange={e=>setForm(p=>({...p,predio:{...p.predio,nomeResponsavel:e.target.value}}))}/></Field>
        <div className="full"><strong>3. Equipamentos</strong></div>
        <Field className="full" label="Número de elevadores"><input type="number" min={1} max={20} required value={form.elevadores.length}
          onChange={e=>setQuantity(Number(e.target.value))}/><small>Preencha a identificação, marca e modelo de cada elevador.</small></Field>
        {form.elevadores.map((item,i)=><div key={i} className="full" style={{border:'1px solid #dbe4ef',borderRadius:12,padding:12}}>
          <strong>Elevador {i+1}</strong><div className="form-grid" style={{marginTop:12}}>
            {(['identificacao','marca','modelo'] as const).map(k=><Field key={k} label={{identificacao:'Identificação',marca:'Marca',modelo:'Modelo'}[k]}>
              <input required maxLength={120} value={item[k]} onChange={e=>setForm(p=>({...p,
                elevadores:p.elevadores.map((x,idx)=>idx===i?{...x,[k]:e.target.value}:x)}))}/></Field>)}
          </div>
        </div>)}
        <div className="form-actions full"><Button variant="secondary" onClick={()=>setModal(null)}>Cancelar</Button>
          <Button type="submit" disabled={saving}>{saving?'Salvando...':'Cadastrar cliente completo'}</Button></div>
      </form>
    </Modal>}
    {modal==='edit'&&editing&&<Modal title="Editar cliente" subtitle="Edite os contatos aqui; edifícios e elevadores podem ser editados no menu Prédios e elevadores."
      wide onClose={()=>setModal(null)}><form className="form-grid" onSubmit={submitEdit}>
        {clientFields(editForm,setEditForm)}
        <div className="form-actions full"><Button variant="secondary" onClick={()=>setModal(null)}>Cancelar</Button>
          <Button type="submit" disabled={saving}>{saving?'Salvando...':'Salvar alterações'}</Button></div>
      </form></Modal>}
  </>;
}
