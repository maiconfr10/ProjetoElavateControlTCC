import {useState, type FormEvent} from 'react';
import {Building2, CircleAlert, Gauge, MapPin, Pencil, Search} from 'lucide-react';
import {useApp} from '../context/AppContext';
import type {Building,Elevator,ElevatorStatus} from '../types';
import {Badge, Button, EmptyState, Field, Modal, PageHeader, Panel} from '../components/UI';

export default function Assets(){
  const {db,user,access,update,notify}=useApp();
  const [tab,setTab]=useState<'elevators'|'buildings'>('elevators');
  const [search,setSearch]=useState('');
  const [selectedBuilding,setSelectedBuilding]=useState<Building|null>(null);
  const [selectedElevator,setSelectedElevator]=useState<Elevator|null>(null);
  const [buildingForm,setBuildingForm]=useState({nome:'',endereco:'',nomeResponsavel:''});
  const [elevatorForm,setElevatorForm]=useState({identificacao:'',marca:'',modelo:'',status:'Operacional' as ElevatorStatus,pendencia:''});
  const [saving,setSaving]=useState(false);
  const admin=user.perfil==='admin';
  const buildings=access.buildings;
  const elevators=access.elevators;
  const shownBuildings=buildings.filter(b=>[b.nome,b.endereco,db.clients.find(c=>c.id===b.clienteId)?.nome].join(' ').toLowerCase().includes(search.toLowerCase()));
  const shownElevators=elevators.filter(e=>[e.identificacao,e.marca,e.modelo,db.buildings.find(b=>b.id===e.predioId)?.nome].join(' ').toLowerCase().includes(search.toLowerCase()));
  const fail=(err:unknown)=>notify(err instanceof Error?err.message:'Falha ao salvar alterações.');
  const openBuilding=(b:Building)=>{setSelectedBuilding(b);setBuildingForm({nome:b.nome,endereco:b.endereco,nomeResponsavel:b.nomeResponsavel||''});};
  const openElevator=(e:Elevator)=>{setSelectedElevator(e);setElevatorForm({identificacao:e.identificacao,marca:e.marca,modelo:e.modelo,status:e.status,pendencia:e.pendencia||''});};
  const saveBuilding=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();if(!selectedBuilding||saving)return;
    setSaving(true);try{await update('buildings',selectedBuilding.id,buildingForm);setSelectedBuilding(null);}catch(err){fail(err);}finally{setSaving(false);}
  };
  const saveElevator=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();if(!selectedElevator||saving)return;
    setSaving(true);try{await update('elevators',selectedElevator.id,elevatorForm);setSelectedElevator(null);}catch(err){fail(err);}finally{setSaving(false);}
  };
  return <>
    <PageHeader eyebrow="ESTRUTURA / PATRIMÔNIO" title={admin?'Prédios e elevadores':'Elevadores do condomínio'}
      subtitle={admin?'Consulte e edite equipamentos cadastrados no menu Clientes.':'Acompanhe os equipamentos e pendências dos seus prédios.'}/>
    <div className="asset-metrics">
      <div><Building2 size={19}/><strong>{buildings.length.toString().padStart(2,'0')}</strong><span>Prédios</span></div>
      <div><Gauge size={19}/><strong>{elevators.length.toString().padStart(2,'0')}</strong><span>Elevadores</span></div>
      <div><CircleAlert size={19}/><strong>{elevators.filter(e=>e.status!=='Operacional').length.toString().padStart(2,'0')}</strong><span>Com atenção</span></div>
    </div>
    <Panel title="Unidades e equipamentos" subtitle="Novos cadastros são realizados no menu Clientes">
      <div className="table-controls"><div className="tab-buttons">
        <button className={tab==='elevators'?'active':''} onClick={()=>{setTab('elevators');setSearch('');}}>Elevadores</button>
        <button className={tab==='buildings'?'active':''} onClick={()=>{setTab('buildings');setSearch('');}}>Prédios</button></div>
        <label className="search-control"><Search size={17}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Buscar por cliente, prédio ou equipamento"/></label>
      </div>
      {tab==='elevators'?(shownElevators.length?<div className="table-scroll"><table className="data-table"><thead><tr>
        <th>EQUIPAMENTO</th><th>PRÉDIO / CLIENTE</th><th>MARCA / MODELO</th><th>SITUAÇÃO</th><th>PENDÊNCIA</th><th>AÇÃO</th>
      </tr></thead><tbody>{shownElevators.map(e=>{
        const b=db.buildings.find(b=>b.id===e.predioId);
        const c=db.clients.find(c=>c.id===b?.clienteId);
        return <tr key={e.id}><td><strong className="table-main">{e.identificacao}</strong><small className="table-secondary">{e.id}</small></td>
          <td>{b?.nome||'—'}<small className="table-secondary">{c?.nome||'—'}</small></td>
          <td>{e.marca}<small className="table-secondary">{e.modelo||'—'}</small></td>
          <td><Badge>{e.status}</Badge></td><td className="table-narrow">{e.pendencia||'Nenhuma'}</td>
          <td>{admin&&<button title="Editar elevador" className="row-action" onClick={()=>openElevator(e)}><Pencil size={18}/></button>}</td></tr>;
      })}</tbody></table></div>:<EmptyState title="Nenhum elevador encontrado"/>):
      (shownBuildings.length?<div className="buildings-grid">{shownBuildings.map(b=>{
        const c=db.clients.find(c=>c.id===b.clienteId);
        const count=elevators.filter(e=>e.predioId===b.id).length;
        return <div className="building-card" key={b.id}>
          <div className="building-icon"><Building2 size={23}/></div><strong>{b.nome}</strong>
          <span>{c?.nome||'—'}</span>
          {b.nomeResponsavel&&<small>Síndico / administrativo: {b.nomeResponsavel}</small>}
          <small><MapPin size={13}/>{b.endereco}</small>
          <div className="building-card-footer"><Gauge size={15}/>{count} elevador(es)</div>
          {admin&&<Button variant="secondary" icon={Pencil} onClick={()=>openBuilding(b)}>Editar prédio</Button>}
        </div>;
      })}</div>:<EmptyState title="Nenhum prédio encontrado"/>)}
    </Panel>
    {selectedBuilding&&admin&&<Modal title="Editar prédio do cliente" subtitle={`Cliente: ${db.clients.find(c=>c.id===selectedBuilding.clienteId)?.nome||'—'} (vínculo preservado)`}
      onClose={()=>setSelectedBuilding(null)} wide><form className="form-grid" onSubmit={saveBuilding}>
        <Field className="full" label="Nome / identificação do prédio"><input required maxLength={160} value={buildingForm.nome} onChange={e=>setBuildingForm({...buildingForm,nome:e.target.value})}/></Field>
        <Field className="full" label="Endereço"><input required maxLength={300} value={buildingForm.endereco} onChange={e=>setBuildingForm({...buildingForm,endereco:e.target.value})}/></Field>
        <Field className="full" label="Síndico ou responsável administrativo"><input required maxLength={160} value={buildingForm.nomeResponsavel} onChange={e=>setBuildingForm({...buildingForm,nomeResponsavel:e.target.value})}/></Field>
        <div className="form-actions full"><Button variant="secondary" onClick={()=>setSelectedBuilding(null)}>Cancelar</Button><Button type="submit" disabled={saving}>{saving?'Salvando...':'Salvar prédio'}</Button></div>
      </form></Modal>}
    {selectedElevator&&admin&&<Modal title="Editar elevador" subtitle="Altere os dados cadastrados, preservando o vínculo com o prédio."
      onClose={()=>setSelectedElevator(null)} wide><form className="form-grid" onSubmit={saveElevator}>
        <Field label="Identificação"><input required maxLength={120} value={elevatorForm.identificacao} onChange={e=>setElevatorForm({...elevatorForm,identificacao:e.target.value})}/></Field>
        <Field label="Marca"><input required maxLength={120} value={elevatorForm.marca} onChange={e=>setElevatorForm({...elevatorForm,marca:e.target.value})}/></Field>
        <Field label="Modelo"><input required maxLength={120} value={elevatorForm.modelo} onChange={e=>setElevatorForm({...elevatorForm,modelo:e.target.value})}/></Field>
        <Field label="Situação"><select value={elevatorForm.status} onChange={e=>setElevatorForm({...elevatorForm,status:e.target.value as ElevatorStatus})}>
          {['Operacional','Em manutenção','Fora de serviço'].map(s=><option key={s}>{s}</option>)}</select></Field>
        <Field className="full" label="Pendência técnica"><textarea rows={3} value={elevatorForm.pendencia} onChange={e=>setElevatorForm({...elevatorForm,pendencia:e.target.value})}/></Field>
        <div className="form-actions full"><Button variant="secondary" onClick={()=>setSelectedElevator(null)}>Cancelar</Button><Button type="submit" disabled={saving}>{saving?'Salvando...':'Salvar elevador'}</Button></div>
      </form></Modal>}
  </>;
}
