from ai_edge_litert.interpreter import Interpreter
import numpy as np, subprocess, os
i=Interpreter(model_path='assets/detect.tflite',num_threads=3);i.allocate_tensors()
strs=[f"{r}x{z}" for r in [0,90,180,270] for z in [1,2,4]]
for r in strs + ['empty']:
 a=np.fromfile('tmp/cropped%s.rgb'%r,np.uint8) if r!='empty' else np.full((320,320,3),125,dtype=np.uint8)
 i.set_tensor(i.get_input_details()[0]['index'],a.reshape((1,320,320,3)));i.invoke()
 boxes,labels,scores,count=[i.get_tensor(t['index'])[0] for t in i.get_output_details()]
 good=np.where((scores>=.46)&(labels==0))[0]
 print('camera',r,'hits',len(good),'person score',scores[good])
 assert (r=='empty')==(len(good)==0)
 if len(good):
  y,x,b,a=boxes[good[0]]
  assert .13<(.5-x)/(a-x)<.87 and .1<(.5-y)/(b-y)<.89
