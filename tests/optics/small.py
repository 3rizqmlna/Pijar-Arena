from ai_edge_litert.interpreter import Interpreter
import numpy as np,struct
i=Interpreter(model_path='assets/detect.tflite',num_threads=3);i.allocate_tensors()
with open('tmp/tiny.bin','wb') as dest:
 for rot in [0,90,180,270]:
  for z in range(4,11):
   for mag in (1,2):
    a=np.fromfile(f'tmp/tiny{rot}_{z}_{mag}.rgb',np.uint8)
    i.set_tensor(i.get_input_details()[0]['index'],a.reshape((1,320,320,3)));i.invoke()
    boxes,labels,scores,count=[i.get_tensor(t['index'])[0] for t in i.get_output_details()]
    count=int(np.ravel(count)[0])
    dest.write(struct.pack('>i',count))
    for k in range(count):dest.write(struct.pack('>6f',*boxes[k],labels[k],scores[k]))
