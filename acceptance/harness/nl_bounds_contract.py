"""Exact source-pinned six-context operational contract; historical v1 stays v1."""
import hashlib
from validate_replay_contract import read
SIX={
 'Lprob_0003;.lengthOfLongestSubstring(Ljava/lang/String;)I':('7e7c7043eb96191900074120cc61f428be1f78d938063a9545d7e15bdc084e78',128,{'149':16,'254':16}),
 'Lprob_0242;.isAnagram(Ljava/lang/String;Ljava/lang/String;)Z':('23e965e08f1669416fb464e59541ecafeae5a7e256208e0c6b98c53f6a6e23ca',26,{'186':16,'319':26}),
 'Lprob_0383;.canConstruct(Ljava/lang/String;Ljava/lang/String;)Z':('07f5ee5d4cf8d9f0fc6269243ff9c7143e0ec1cef0be6a9619c1b347304cb936',26,{'129':16,'238':16}),
 'Lprob_0387;.firstUniqChar(Ljava/lang/String;)I':('a39847dc5a23b69a4c3e9f88636df304048e27fccdce474486dc8e67776b0f8b',26,{'128':16,'214':16}),
 'Lprob_0389;.findTheDifference(Ljava/lang/String;Ljava/lang/String;)C':('ca74e4a74c00e6fa7ecb5533bb159829da4e772f4aff9a04958f6e3d3e457c6a',26,{'115':16,'210':17}),
 'Lprob_0424;.characterReplacement(Ljava/lang/String;I)I':('7f3a884ce6dedd4e81dbb11ad0b021b1a389a1470cad51ecb972b4a6bfe5b5e9',26,{'169':16})}
def validate(folder):
 config=read(folder/'producer-config.json')
 if config.get('graphValidationVersion')!=2:return None
 assert config.get('executionBoundsArtifact')=='producer-execution-bounds.json','BOUNDS_ROLE'
 data=read(folder/'producer-execution-bounds.json')
 assert data['schemaVersion']==1 and data['inputContainerBound']==8 and data['stringUtf16Bound']==16 and data['postStateArrayBound']==128 and data['defaultLoopBound']==3,'INPUT_POST_BOUNDS'
 assert data['sourceSnapshotId']==(folder/'snapshot/snapshot.txt').read_text().splitlines()[0],'BOUNDS_SNAPSHOT'
 if data['revision']=='M3_NL_SIX_HEAP_LOOP_V1':
  digest,cells,loops=SIX[data['bindingId']]
  assert any(hashlib.sha256(p.read_bytes()).hexdigest()==digest for p in (folder/'snapshot').rglob('*.java')),'BOUNDS_SOURCE_BYTES'
  assert data['internalArrayLength']==cells and data['internalCellLimit']==cells and data['internalAllocationLimit']==1 and data['loopLimitsBySourceStart']==loops,'SCOPED_HEAP_LOOP_POLICY'
  assert config['method']==data['bindingId'][1:].replace(';.', '#',1),'BOUNDS_METHOD'
 else:
  assert data['revision']=='D08_D15_V1' and data['internalArrayLength']==8 and data['internalCellLimit']==2**63-1 and data['internalAllocationLimit']==2**31-1 and not data['loopLimitsBySourceStart'],'DEFAULT_POLICY'
 return data
def loop_limit(folder,node):
 data=validate(folder)
 if not data:return 3
 mode=read(folder/'producer-config.json')['coverage']
 records=[l.split('\t') for l in (folder/f'cfg-{mode}.txt').read_text().splitlines() if l.startswith('NODE\t')]
 match=next(r for r in records if r[1]==node)
 return data['loopLimitsBySourceStart'].get(match[4],3)
def bound_text(folder,item):
 reason=item['reason'];node=item['boundNode']
 if reason=='LOOP_BOUND':detail='loopBound='+str(loop_limit(folder,node))
 elif reason=='INTERNAL_HEAP_BOUND':
  data=validate(folder);assert data and data['revision']=='M3_NL_SIX_HEAP_LOOP_V1','UNREVIEWED_HEAP_BOUND'
  detail='internalArrayLength='+str(data['internalArrayLength'])
  stats=read(folder/item['id']/'bound-details.json')
  assert stats['arrayLengthLimit']==data['internalArrayLength'] and stats['cellLimit']==data['internalCellLimit'] and stats['allocationLimit']==data['internalAllocationLimit'],'HEAP_BOUND_DETAILS'
  assert stats['requestedLength']>data['internalArrayLength'] or stats['allocatedCells']+stats['requestedLength']>data['internalCellLimit'] or stats['allocations']>=data['internalAllocationLimit'],'UNTRIGGERED_HEAP_BOUND'
 elif reason=='CONTAINER_BOUND':detail='containerBound=8'
 elif reason=='STRING_BOUND':detail='stringBound=16'
 elif reason=='CALL_DEPTH_BOUND':detail='callDepthBound=3'
 else:raise AssertionError('INVALID_BOUND_REASON')
 return 'reason='+reason+'\n'+detail+'\nnode='+node+'\n'
