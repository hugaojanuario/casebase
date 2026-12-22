/** The English text is the key. A text missing in one language does not compile. */
const pt = {
  // Shell
  'Tickets': 'Chamados', 'Solved cases': 'Casos resolvidos', 'Triage': 'Triagem', 'Knowledge': 'Conhecimento', 'Import': 'Importar',
  'Repositories': 'Repositórios', 'Modules': 'Módulos', 'Administration': 'Administração', 'Access': 'Acesso', 'Status': 'Status',
  'Evaluation': 'Avaliação', 'Collapse menu': 'Recolher menu', 'Expand menu': 'Abrir menu', 'Main': 'Principal',
  'Search solved cases': 'Buscar casos resolvidos', 'Your account': 'Sua conta', 'Administrator': 'Administrador', 'Personal key': 'Chave pessoal',
  'Settings': 'Configurações', 'Log out': 'Sair', 'Log in to casebase': 'Entrar no casebase', 'API key': 'Chave de API', 'Continue': 'Continuar',
  'Ask the administrator for a personal key. The administrator uses the CASEBASE_API_KEY of the server.':
    'Peça uma chave pessoal ao administrador. O administrador usa a CASEBASE_API_KEY do servidor.',
  'This key is not valid.': 'Esta chave não é válida.', 'The server did not answer.': 'O servidor não respondeu.',
  'The service did not answer.': 'O serviço não respondeu.',
  'This key is no longer valid. Log in again.': 'Esta chave não vale mais. Entre de novo.',
  // Settings
  'Profile': 'Perfil', 'Language': 'Idioma', 'Appearance': 'Aparência', 'Close': 'Fechar', 'Profile photo': 'Foto de perfil',
  'It is saved on the server, and appears wherever you log in with your key.': 'Fica salva no servidor e aparece onde você entrar com a sua chave.',
  'Change photo': 'Alterar foto', 'Remove photo': 'Remover foto', 'Name': 'Nome',
  'This file is not an image that the browser can open.': 'Este arquivo não é uma imagem que o navegador consiga abrir.',
  'Language of the panel': 'Idioma do painel', 'Automatic, now {0}': 'Automático, agora {0}',
  'The automatic option follows the language of your browser.': 'A opção automática segue o idioma do seu navegador.',
  'Theme': 'Tema', 'Dark': 'Escuro', 'Light': 'Claro',
  // Search
  'Symptom': 'Sintoma', 'Symptom or error message': 'Sintoma ou mensagem de erro', 'Stack': 'Stack', 'Any stack': 'Qualquer stack', 'Search': 'Buscar',
  'Has this happened before?': 'Isso já aconteceu antes?',
  'Symptom or error message, in Portuguese or English': 'Sintoma ou mensagem de erro, em português ou inglês',
  'Results': 'Resultados', 'Recent cases': 'Casos recentes', 'Solved': 'Resolvido', 'Root cause': 'Causa raiz', 'Solution': 'Solução',
  'Changed files': 'Arquivos alterados', 'No similar case': 'Nenhum caso parecido', 'Try other words, or remove the stack.': 'Tente outras palavras ou tire a stack.',
  // Triage
  'What broke this time?': 'O que quebrou desta vez?', 'Ticket': 'Chamado',
  'Paste the whole ticket, with the error messages': 'Cole o chamado inteiro, com as mensagens de erro',
  'Analyzing, it may take two minutes…': 'Analisando, pode levar dois minutos…', 'Analyzing': 'Analisando', 'Examples': 'Exemplos',
  'Cases and files only': 'Só casos e arquivos', 'Error 500 on export': 'Erro 500 na exportação', 'Null pointer': 'Null pointer', 'Slow report': 'Relatório lento',
  'The invoice PDF fails with error 500 when the customer has no address.': 'O PDF da fatura falha com erro 500 quando o cliente não tem endereço.',
  'NullPointerException when saving an owner without a telephone number.': 'NullPointerException ao salvar um owner sem telefone.',
  'The monthly report takes more than five minutes and ends with a timeout.': 'O relatório mensal leva mais de cinco minutos e termina em timeout.',
  'unknown stack': 'stack desconhecida', 'from cache': 'do cache',
  'The server has no diagnosis for this ticket. The cases and files below are still useful, and Claude Code can continue from them.':
    'O servidor não tem um diagnóstico para este chamado. Os casos e arquivos abaixo ainda ajudam, e o Claude Code pode continuar a partir deles.',
  'Probable cause': 'Causa provável', '{0} confidence': '{0} de confiança', 'Files to check': 'Arquivos para verificar', 'Similar cases': 'Casos parecidos',
  'None found.': 'Nenhum encontrado.',
  // Import
  'Any Markdown is accepted, and headings such as Problema, Causa and Solução improve the result. Importing the same path again updates it.':
    'Qualquer Markdown é aceito, e títulos como Problema, Causa e Solução melhoram o resultado. Importar o mesmo caminho de novo atualiza o registro.',
  'What the files are': 'O que são os arquivos', 'A problem and what fixed it': 'Um problema e o que resolveu', 'Documentation': 'Documentação',
  'How something works': 'Como algo funciona', 'Drop files here, or choose them. Accepted: .md, .markdown and .txt': 'Solte os arquivos aqui ou escolha. Aceitos: .md, .markdown e .txt',
  'Choose files': 'Escolher arquivos', 'Choose a folder': 'Escolher pasta', '{0} of {1} files, {2} with errors': '{0} de {1} arquivos, {2} com erro',
  'No .md, .markdown or .txt file there.': 'Nenhum arquivo .md, .markdown ou .txt ali.', 'Last cases': 'Últimos casos', 'Last documents': 'Últimos documentos',
  'Title': 'Título', 'Index': 'Índice', 'Indexed': 'Indexado', 'Waiting': 'Aguardando', 'Delete': 'Excluir', 'None yet.': 'Nenhum ainda.', 'Origin': 'Origem',
  'Imported': 'Importado', 'Click again to confirm': 'Clique de novo para confirmar',
  // Repositories
  'The server reads the last commit of each one, maps the code and saves its Markdown files. It looks for news every hour.':
    'O servidor lê o último commit de cada um, mapeia o código e salva os arquivos Markdown. Ele procura novidades a cada hora.',
  'Address': 'Endereço', 'Branch': 'Branch', 'Default': 'Padrão', 'Add repository': 'Adicionar repositório', 'Code files': 'Arquivos de código', 'Documents': 'Documentos',
  'Updated': 'Atualizado', 'Never': 'Nunca', 'Update': 'Atualizar', 'Remove': 'Remover', 'No repository yet': 'Nenhum repositório ainda',
  'Add the address of one to give the assistants a map of its code.': 'Adicione o endereço de um para dar aos assistentes um mapa do código.',
  'Reading': 'Lendo', 'Ready': 'Pronto', 'Failed': 'Falhou',
  // Modules
  'What the assistant reads about a module before working on it. Saving an existing one replaces its description.':
    'O que o assistente lê sobre um módulo antes de mexer nele. Salvar um que já existe substitui a descrição.',
  'Create module': 'Criar módulo', 'New module': 'Novo módulo', 'Edit {0}': 'Editar {0}', 'System': 'Sistema', 'Module': 'Módulo',
  'Stack, separated by commas': 'Stack, separada por vírgulas', 'Source paths, one per line': 'Caminhos do código, um por linha',
  'What it does, business rules, who uses it': 'O que faz, regras de negócio, quem usa', 'Save': 'Salvar', 'Cancel': 'Cancelar',
  'No module yet': 'Nenhum módulo ainda', 'Describe the ones that receive most tickets first.': 'Descreva primeiro os que recebem mais chamados.',
  // Access
  'Each person has a key. Claude Code uses it to reach this server, and the cases record who wrote them.':
    'Cada pessoa tem uma chave. O Claude Code a usa para acessar este servidor, e os casos registram quem os escreveu.',
  'Name of the person': 'Nome da pessoa', 'Create key': 'Criar chave', 'Key of {0}': 'Chave de {0}',
  'Copy it now: it is not shown again. In the terminal of this person, run:': 'Copie agora: ela não aparece de novo. No terminal da pessoa, rode:',
  'Copied': 'Copiado', 'Copy commands': 'Copiar comandos', 'Created': 'Criada', 'Last used': 'Último uso', 'Revoked': 'Revogada', 'Active': 'Ativa', 'Revoke': 'Revogar',
  'No personal key yet': 'Nenhuma chave pessoal ainda', 'Create one for each person of the team.': 'Crie uma para cada pessoa do time.',
  // Status
  'What the server knows and how it is configured.': 'O que o servidor sabe e como está configurado.', 'Index everything again': 'Indexar tudo de novo',
  '{0} items queued': '{0} itens na fila', 'Cases': 'Casos', 'Tables': 'Tabelas', 'Saved queries': 'Consultas salvas', '{0} waiting': '{0} aguardando', 'All indexed': 'Tudo indexado',
  'Configuration': 'Configuração', 'Set by environment variables on the server, because it holds secrets.': 'Definida por variáveis de ambiente no servidor, porque contém segredos.',
  'Setting': 'Item', 'Value': 'Valor', 'Variable': 'Variável', 'Search model': 'Modelo de busca', 'Off, text search only': 'Desligado, só busca por palavras',
  'Triage model of the server': 'Modelo de triagem do servidor', 'Off, only the assistants of the team': 'Desligado, só os assistentes do time', 'No answer': 'Sem resposta',
  'Triage of GitHub issues': 'Triagem de issues do GitHub', 'Off': 'Desligada', 'Private repositories': 'Repositórios privados', 'Token for {0}': 'Token para {0}', 'No token': 'Sem token',
  'Allowed Git servers': 'Servidores Git permitidos', 'Names masked before saving': 'Nomes mascarados antes de salvar', 'None': 'Nenhum',
  // Evaluation
  'How well search and triage did in each measured run.': 'Como a busca e a triagem se saíram em cada medição.', 'When': 'Quando', 'Dataset': 'Dataset', 'Variant': 'Variante',
  'No run saved yet': 'Nenhuma medição salva ainda', 'See {0}.': 'Veja {0}.',
  // Answers of the server
  'changed in {0}': 'alterado em {0}', 'matches the ticket in the code map': 'combina com o chamado no mapa de código',
  'Only the key of the installation (CASEBASE_API_KEY) can do this.': 'Só a chave da instalação (CASEBASE_API_KEY) pode fazer isso.',
  'Internal error.': 'Erro interno.', 'Invalid data.': 'Dados inválidos.', 'Case is empty.': 'O caso está vazio.', 'Document is empty.': 'O documento está vazio.',
  'Invalid repository URL.': 'Endereço de repositório inválido.', 'The repository is empty.': 'O repositório está vazio.',
  'Repository already registered: {0}': 'Repositório já cadastrado: {0}',
  'There is already an active key for {0}. Revoke it first.': 'Já existe uma chave ativa para {0}. Revogue a atual primeiro.',
  'Host not allowed: {0}. Allowed: {1}. The server sets them in GIT_ALLOWED_HOSTS.': 'Servidor não permitido: {0}. Permitidos: {1}. O servidor define a lista em GIT_ALLOWED_HOSTS.',
  'Use the HTTPS address of the repository, like https://github.com/owner/name, without user or password.':
    'Use o endereço HTTPS do repositório, como https://github.com/owner/name, sem usuário nem senha.',
  'Repository not found or access denied. For a private one, check GIT_HOST, GIT_USERNAME and GIT_TOKEN on the server.':
    'Repositório não encontrado ou sem acesso. Se for privado, confira GIT_HOST, GIT_USERNAME e GIT_TOKEN no servidor.',
  'The photo must have at most 512 KB.': 'A foto deve ter no máximo 512 KB.',
  'The photo must be a JPEG, PNG or WebP image.': 'A foto deve ser uma imagem JPEG, PNG ou WebP.',
};

export type Text = keyof typeof pt;

const es: Record<Text, string> = {
  'Tickets': 'Tickets', 'Solved cases': 'Casos resueltos', 'Triage': 'Triaje', 'Knowledge': 'Conocimiento', 'Import': 'Importar',
  'Repositories': 'Repositorios', 'Modules': 'Módulos', 'Administration': 'Administración', 'Access': 'Acceso', 'Status': 'Estado',
  'Evaluation': 'Evaluación', 'Collapse menu': 'Contraer menú', 'Expand menu': 'Abrir menú', 'Main': 'Principal',
  'Search solved cases': 'Buscar casos resueltos', 'Your account': 'Tu cuenta', 'Administrator': 'Administrador', 'Personal key': 'Clave personal',
  'Settings': 'Configuración', 'Log out': 'Salir', 'Log in to casebase': 'Entrar en casebase', 'API key': 'Clave de API', 'Continue': 'Continuar',
  'Ask the administrator for a personal key. The administrator uses the CASEBASE_API_KEY of the server.':
    'Pide una clave personal al administrador. El administrador usa la CASEBASE_API_KEY del servidor.',
  'This key is not valid.': 'Esta clave no es válida.', 'The server did not answer.': 'El servidor no respondió.',
  'The service did not answer.': 'El servicio no respondió.',
  'This key is no longer valid. Log in again.': 'Esta clave ya no es válida. Entra de nuevo.',
  'Profile': 'Perfil', 'Language': 'Idioma', 'Appearance': 'Apariencia', 'Close': 'Cerrar', 'Profile photo': 'Foto de perfil',
  'It is saved on the server, and appears wherever you log in with your key.': 'Se guarda en el servidor y aparece donde entres con tu clave.',
  'Change photo': 'Cambiar foto', 'Remove photo': 'Quitar foto', 'Name': 'Nombre',
  'This file is not an image that the browser can open.': 'Este archivo no es una imagen que el navegador pueda abrir.',
  'Language of the panel': 'Idioma del panel', 'Automatic, now {0}': 'Automático, ahora {0}',
  'The automatic option follows the language of your browser.': 'La opción automática sigue el idioma de tu navegador.',
  'Theme': 'Tema', 'Dark': 'Oscuro', 'Light': 'Claro',
  'Symptom': 'Síntoma', 'Symptom or error message': 'Síntoma o mensaje de error', 'Stack': 'Stack', 'Any stack': 'Cualquier stack', 'Search': 'Buscar',
  'Has this happened before?': '¿Esto ya pasó antes?',
  'Symptom or error message, in Portuguese or English': 'Síntoma o mensaje de error, en portugués o inglés',
  'Results': 'Resultados', 'Recent cases': 'Casos recientes', 'Solved': 'Resuelto', 'Root cause': 'Causa raíz', 'Solution': 'Solución',
  'Changed files': 'Archivos modificados', 'No similar case': 'Ningún caso parecido', 'Try other words, or remove the stack.': 'Prueba otras palabras o quita el stack.',
  'What broke this time?': '¿Qué se rompió esta vez?', 'Ticket': 'Ticket',
  'Paste the whole ticket, with the error messages': 'Pega el ticket completo, con los mensajes de error',
  'Analyzing, it may take two minutes…': 'Analizando, puede tardar dos minutos…', 'Analyzing': 'Analizando', 'Examples': 'Ejemplos',
  'Cases and files only': 'Solo casos y archivos', 'Error 500 on export': 'Error 500 al exportar', 'Null pointer': 'Null pointer', 'Slow report': 'Informe lento',
  'The invoice PDF fails with error 500 when the customer has no address.': 'El PDF de la factura falla con error 500 cuando el cliente no tiene dirección.',
  'NullPointerException when saving an owner without a telephone number.': 'NullPointerException al guardar un owner sin teléfono.',
  'The monthly report takes more than five minutes and ends with a timeout.': 'El informe mensual tarda más de cinco minutos y termina en timeout.',
  'unknown stack': 'stack desconocido', 'from cache': 'de la caché',
  'The server has no diagnosis for this ticket. The cases and files below are still useful, and Claude Code can continue from them.':
    'El servidor no tiene un diagnóstico para este ticket. Los casos y archivos de abajo siguen siendo útiles, y Claude Code puede continuar a partir de ellos.',
  'Probable cause': 'Causa probable', '{0} confidence': '{0} de confianza', 'Files to check': 'Archivos para revisar', 'Similar cases': 'Casos parecidos',
  'None found.': 'Ninguno encontrado.',
  'Any Markdown is accepted, and headings such as Problema, Causa and Solução improve the result. Importing the same path again updates it.':
    'Se acepta cualquier Markdown, y títulos como Problema, Causa y Solução mejoran el resultado. Importar la misma ruta de nuevo actualiza el registro.',
  'What the files are': 'Qué son los archivos', 'A problem and what fixed it': 'Un problema y lo que lo resolvió', 'Documentation': 'Documentación',
  'How something works': 'Cómo funciona algo', 'Drop files here, or choose them. Accepted: .md, .markdown and .txt': 'Suelta los archivos aquí o elígelos. Se aceptan: .md, .markdown y .txt',
  'Choose files': 'Elegir archivos', 'Choose a folder': 'Elegir carpeta', '{0} of {1} files, {2} with errors': '{0} de {1} archivos, {2} con errores',
  'No .md, .markdown or .txt file there.': 'No hay ningún archivo .md, .markdown o .txt ahí.', 'Last cases': 'Últimos casos', 'Last documents': 'Últimos documentos',
  'Title': 'Título', 'Index': 'Índice', 'Indexed': 'Indexado', 'Waiting': 'En espera', 'Delete': 'Eliminar', 'None yet.': 'Ninguno todavía.', 'Origin': 'Origen',
  'Imported': 'Importado', 'Click again to confirm': 'Haz clic de nuevo para confirmar',
  'The server reads the last commit of each one, maps the code and saves its Markdown files. It looks for news every hour.':
    'El servidor lee el último commit de cada uno, mapea el código y guarda sus archivos Markdown. Busca novedades cada hora.',
  'Address': 'Dirección', 'Branch': 'Rama', 'Default': 'Predeterminada', 'Add repository': 'Añadir repositorio', 'Code files': 'Archivos de código', 'Documents': 'Documentos',
  'Updated': 'Actualizado', 'Never': 'Nunca', 'Update': 'Actualizar', 'Remove': 'Quitar', 'No repository yet': 'Ningún repositorio todavía',
  'Add the address of one to give the assistants a map of its code.': 'Añade la dirección de uno para dar a los asistentes un mapa de su código.',
  'Reading': 'Leyendo', 'Ready': 'Listo', 'Failed': 'Falló',
  'What the assistant reads about a module before working on it. Saving an existing one replaces its description.':
    'Lo que el asistente lee sobre un módulo antes de trabajar en él. Guardar uno que ya existe reemplaza su descripción.',
  'Create module': 'Crear módulo', 'New module': 'Nuevo módulo', 'Edit {0}': 'Editar {0}', 'System': 'Sistema', 'Module': 'Módulo',
  'Stack, separated by commas': 'Stack, separado por comas', 'Source paths, one per line': 'Rutas del código, una por línea',
  'What it does, business rules, who uses it': 'Qué hace, reglas de negocio, quién lo usa', 'Save': 'Guardar', 'Cancel': 'Cancelar',
  'No module yet': 'Ningún módulo todavía', 'Describe the ones that receive most tickets first.': 'Describe primero los que reciben más tickets.',
  'Each person has a key. Claude Code uses it to reach this server, and the cases record who wrote them.':
    'Cada persona tiene una clave. Claude Code la usa para acceder a este servidor, y los casos registran quién los escribió.',
  'Name of the person': 'Nombre de la persona', 'Create key': 'Crear clave', 'Key of {0}': 'Clave de {0}',
  'Copy it now: it is not shown again. In the terminal of this person, run:': 'Cópiala ahora: no se vuelve a mostrar. En la terminal de esta persona, ejecuta:',
  'Copied': 'Copiado', 'Copy commands': 'Copiar comandos', 'Created': 'Creada', 'Last used': 'Último uso', 'Revoked': 'Revocada', 'Active': 'Activa', 'Revoke': 'Revocar',
  'No personal key yet': 'Ninguna clave personal todavía', 'Create one for each person of the team.': 'Crea una para cada persona del equipo.',
  'What the server knows and how it is configured.': 'Lo que el servidor sabe y cómo está configurado.', 'Index everything again': 'Indexar todo de nuevo',
  '{0} items queued': '{0} elementos en cola', 'Cases': 'Casos', 'Tables': 'Tablas', 'Saved queries': 'Consultas guardadas', '{0} waiting': '{0} en espera', 'All indexed': 'Todo indexado',
  'Configuration': 'Configuración', 'Set by environment variables on the server, because it holds secrets.': 'Definida por variables de entorno en el servidor, porque contiene secretos.',
  'Setting': 'Ajuste', 'Value': 'Valor', 'Variable': 'Variable', 'Search model': 'Modelo de búsqueda', 'Off, text search only': 'Apagado, solo búsqueda por palabras',
  'Triage model of the server': 'Modelo de triaje del servidor', 'Off, only the assistants of the team': 'Apagado, solo los asistentes del equipo', 'No answer': 'Sin respuesta',
  'Triage of GitHub issues': 'Triaje de issues de GitHub', 'Off': 'Apagado', 'Private repositories': 'Repositorios privados', 'Token for {0}': 'Token para {0}', 'No token': 'Sin token',
  'Allowed Git servers': 'Servidores Git permitidos', 'Names masked before saving': 'Nombres enmascarados antes de guardar', 'None': 'Ninguno',
  'How well search and triage did in each measured run.': 'Cómo les fue a la búsqueda y al triaje en cada medición.', 'When': 'Cuándo', 'Dataset': 'Dataset', 'Variant': 'Variante',
  'No run saved yet': 'Ninguna medición guardada todavía', 'See {0}.': 'Consulta {0}.',
  'changed in {0}': 'modificado en {0}', 'matches the ticket in the code map': 'coincide con el ticket en el mapa de código',
  'Only the key of the installation (CASEBASE_API_KEY) can do this.': 'Solo la clave de la instalación (CASEBASE_API_KEY) puede hacer esto.',
  'Internal error.': 'Error interno.', 'Invalid data.': 'Datos no válidos.', 'Case is empty.': 'El caso está vacío.', 'Document is empty.': 'El documento está vacío.',
  'Invalid repository URL.': 'Dirección de repositorio no válida.', 'The repository is empty.': 'El repositorio está vacío.',
  'Repository already registered: {0}': 'Repositorio ya registrado: {0}',
  'There is already an active key for {0}. Revoke it first.': 'Ya existe una clave activa para {0}. Revócala primero.',
  'Host not allowed: {0}. Allowed: {1}. The server sets them in GIT_ALLOWED_HOSTS.': 'Servidor no permitido: {0}. Permitidos: {1}. El servidor los define en GIT_ALLOWED_HOSTS.',
  'Use the HTTPS address of the repository, like https://github.com/owner/name, without user or password.':
    'Usa la dirección HTTPS del repositorio, como https://github.com/owner/name, sin usuario ni contraseña.',
  'Repository not found or access denied. For a private one, check GIT_HOST, GIT_USERNAME and GIT_TOKEN on the server.':
    'Repositorio no encontrado o sin acceso. Si es privado, revisa GIT_HOST, GIT_USERNAME y GIT_TOKEN en el servidor.',
  'The photo must have at most 512 KB.': 'La foto debe tener como máximo 512 KB.',
  'The photo must be a JPEG, PNG or WebP image.': 'La foto debe ser una imagen JPEG, PNG o WebP.',
};

export const TEXTS = { pt, es };
