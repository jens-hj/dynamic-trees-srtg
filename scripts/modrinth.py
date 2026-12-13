"""Preview by default. Create a draft or verify its visibility before an upload."""
import json, os, sys, urllib.request, uuid
from pathlib import Path
root = Path(__file__).resolve().parents[1]
slug = 'dynamic-trees-srtg'
page = (root / 'docs/MODRINTH.md').read_text()
repo = 'https://github.com/jens-hj/' + slug
project = dict(slug=slug, title=page.splitlines()[0][2:], body=page,
               description='Enables Dynamic Trees growth and seeds for SRTG species.',
               project_type='mod', license_id='MIT', categories=['worldgen'],
               client_side='required', server_side='required', source_url=repo,
               issues_url=repo+'/issues', initial_versions=[], is_draft=True,
               requested_status='unlisted')

def request(path, data=None, headers=None):
    token = os.environ.get('MODRINTH_TOKEN') or (Path.home()/'.config/modrinth-token').read_text().strip()
    req = urllib.request.Request('https://api.modrinth.com/v2/project'+path,data,
           {'User-Agent':'jens-hj/'+slug,'Authorization':token,**(headers or {})})
    with urllib.request.urlopen(req,timeout=30) as response:
        return json.load(response)

def verify(p):
    if p.get('slug') != slug or p.get('requested_status') != 'unlisted' or p.get('status') not in ('draft','processing','unlisted'):
        sys.exit('Visibility or slug not confirmed. No upload allowed.')
    print(p['id'],p['status'],p['requested_status'])

if sys.argv[1:]==['--create-draft']:
    boundary=uuid.uuid4().hex
    field='--'+boundary+'\r\nContent-Disposition: form-data; name="data"\r\n\r\n'
    data=(field+json.dumps(project)+'\r\n--'+boundary+'--\r\n').encode()
    created=request('',data,{'Content-Type':'multipart/form-data; boundary='+boundary})
    verify(request('/'+created['id']))
elif sys.argv[1:]==['--verify']:
    verify(request('/'+slug))
elif not sys.argv[1:]:
    print(json.dumps(project,indent=2))
else:
    sys.exit('Expected --create-draft, --verify or no arguments')
